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

interface Props {
  isAnswering: boolean
  conversationId: string | null
  hasPendingQuestion: boolean
  firstMessageId: string | undefined
}

const idle: Props = { isAnswering: false, conversationId: 'c1', hasPendingQuestion: false, firstMessageId: 'm1' }

function renderFollowEnd(viewport: HTMLElement, props: Partial<Props>) {
  return renderHook(
    (current: Props) =>
      useFollowEnd({
        viewportRef: { current: viewport },
        contentRef: { current: null },
        ...current,
      }),
    { initialProps: { ...idle, ...props } },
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
    const { rerender } = renderFollowEnd(viewport, { firstMessageId: undefined })
    expect(viewport.scrollTop).toBe(0)

    rerender({ ...idle, firstMessageId: 'm1' })

    expect(viewport.scrollTop).toBe(2000)
  })

  it('scrolls on request only while it follows the end', () => {
    const { viewport, grow } = aViewport(2000)
    const { result } = renderFollowEnd(viewport, { isAnswering: true })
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

  it('jumps to the end of another conversation once its messages arrive', () => {
    const { viewport, grow } = aViewport(2000)
    const { rerender } = renderFollowEnd(viewport, {})
    userScrollsTo(viewport, 100)

    rerender({ ...idle, conversationId: 'c2' })
    expect(viewport.scrollTop).toBe(100)

    grow(3000)
    rerender({ ...idle, conversationId: 'c2', firstMessageId: 'other' })
    expect(viewport.scrollTop).toBe(3000)
  })

  it('lands at the end of a conversation opened after starting a new one while an answer streams', () => {
    const { viewport, grow } = aViewport(2000)
    const { rerender } = renderFollowEnd(viewport, { isAnswering: true })
    rerender({ isAnswering: true, conversationId: null, hasPendingQuestion: false, firstMessageId: undefined })
    rerender({ isAnswering: true, conversationId: 'older', hasPendingQuestion: false, firstMessageId: undefined })
    grow(3000)

    rerender({ isAnswering: true, conversationId: 'older', hasPendingQuestion: false, firstMessageId: 'o1' })

    expect(viewport.scrollTop).toBe(3000)
  })

  it("leaves a user who scrolled up in a fresh chat where they are when its first question comes back", () => {
    const { viewport } = aViewport(2000)
    const { rerender } = renderFollowEnd(viewport, { conversationId: null, firstMessageId: undefined })
    rerender({ isAnswering: true, conversationId: null, hasPendingQuestion: true, firstMessageId: undefined })
    userScrollsTo(viewport, 100)

    rerender({ isAnswering: true, conversationId: 'new', hasPendingQuestion: true, firstMessageId: undefined })
    rerender({ isAnswering: true, conversationId: 'new', hasPendingQuestion: false, firstMessageId: 'echo' })

    expect(viewport.scrollTop).toBe(100)
  })

  it("leaves a user who scrolled up where they are when a new conversation's first question comes back", () => {
    const { viewport } = aViewport(2000)
    const { rerender } = renderFollowEnd(viewport, {})
    rerender({ isAnswering: false, conversationId: null, hasPendingQuestion: false, firstMessageId: undefined })
    rerender({ isAnswering: true, conversationId: null, hasPendingQuestion: true, firstMessageId: undefined })
    userScrollsTo(viewport, 100)

    rerender({ isAnswering: true, conversationId: 'new', hasPendingQuestion: false, firstMessageId: 'echo' })

    expect(viewport.scrollTop).toBe(100)
  })

  it('stops following when a scrolling key moves the thread', () => {
    const { viewport, grow } = aViewport(2000)
    const { result } = renderFollowEnd(viewport, { isAnswering: true })

    document.body.dispatchEvent(new KeyboardEvent('keydown', { key: 'PageUp', bubbles: true }))
    viewport.scrollTop = 1000
    viewport.dispatchEvent(new Event('scroll'))
    grow(2600)
    result.current()

    expect(viewport.scrollTop).toBe(1000)
  })

  it('keeps following when the key is typed in a field', () => {
    const { viewport, grow } = aViewport(2000)
    const { result } = renderFollowEnd(viewport, { isAnswering: true })
    const field = document.createElement('textarea')
    document.body.append(field)

    field.dispatchEvent(new KeyboardEvent('keydown', { key: ' ', bubbles: true }))
    viewport.scrollTop = 1000
    viewport.dispatchEvent(new Event('scroll'))
    grow(2600)
    result.current()

    expect(viewport.scrollTop).toBe(2600)
    field.remove()
  })
})
