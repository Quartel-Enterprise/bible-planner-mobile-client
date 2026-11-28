import { renderHook } from '@testing-library/react'
import { describe, expect, it } from 'vitest'

import { isAtEnd, useFollowEnd } from './useFollowEnd'

/** A scroll container 500 pixels tall over content of contentHeight pixels; jsdom has no layout to measure. */
function aViewport(contentHeight: number) {
  const viewport = document.createElement('div')
  let height = contentHeight
  Object.defineProperty(viewport, 'clientHeight', { value: 500 })
  Object.defineProperty(viewport, 'scrollHeight', { get: () => height })
  return {
    viewport,
    grow: (next: number) => {
      height = next
    },
  }
}

function renderFollowEnd(viewport: HTMLElement, props: { isAnswering: boolean; firstMessageId: string | undefined }) {
  return renderHook(
    (current) =>
      useFollowEnd({
        viewportRef: { current: viewport },
        contentRef: { current: null },
        ...current,
      }),
    { initialProps: props },
  )
}

function userScrollsTo(viewport: HTMLElement, top: number) {
  viewport.dispatchEvent(new Event('wheel'))
  viewport.scrollTop = top
  viewport.dispatchEvent(new Event('scroll'))
}

describe('isAtEnd', () => {
  it('counts a few pixels short of the end as the end', () => {
    expect(isAtEnd({ scrollTop: 480, scrollHeight: 1000, clientHeight: 500 })).toBe(true)
    expect(isAtEnd({ scrollTop: 400, scrollHeight: 1000, clientHeight: 500 })).toBe(false)
  })
})

describe('useFollowEnd', () => {
  it('lands at the end of a thread once it has messages', () => {
    const { viewport } = aViewport(2000)
    const { rerender } = renderFollowEnd(viewport, { isAnswering: false, firstMessageId: undefined })
    expect(viewport.scrollTop).toBe(0)

    rerender({ isAnswering: false, firstMessageId: 'm1' })

    expect(viewport.scrollTop).toBe(2000)
  })

  it('scrolls on request only while it follows the end', () => {
    const { viewport, grow } = aViewport(2000)
    const { result } = renderFollowEnd(viewport, { isAnswering: true, firstMessageId: 'm1' })
    const scrollToBottom = () => {
      result.current()
    }

    userScrollsTo(viewport, 300)
    grow(2600)
    scrollToBottom()
    expect(viewport.scrollTop).toBe(300)

    userScrollsTo(viewport, 2100)
    scrollToBottom()
    expect(viewport.scrollTop).toBe(2600)
  })

  it('jumps to the end of another conversation once it opens', () => {
    const { viewport, grow } = aViewport(2000)
    const { rerender } = renderFollowEnd(viewport, { isAnswering: false, firstMessageId: 'm1' })
    userScrollsTo(viewport, 100)
    grow(3000)

    rerender({ isAnswering: false, firstMessageId: 'other' })

    expect(viewport.scrollTop).toBe(3000)
  })

  it('leaves a user who scrolled up where they are when a new conversation\'s first question comes back', () => {
    const { viewport } = aViewport(2000)
    const { rerender } = renderFollowEnd(viewport, { isAnswering: false, firstMessageId: 'm1' })
    rerender({ isAnswering: true, firstMessageId: undefined })
    userScrollsTo(viewport, 100)

    rerender({ isAnswering: true, firstMessageId: 'echo' })

    expect(viewport.scrollTop).toBe(100)
  })
})
