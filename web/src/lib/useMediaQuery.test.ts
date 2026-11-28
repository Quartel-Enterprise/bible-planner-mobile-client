import { act, renderHook } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'

import { useMediaQuery } from './useMediaQuery'

function stubMatchMedia(initial: boolean) {
  let matches = initial
  const listeners = new Set<() => void>()
  const matchMedia = vi.fn((media: string) => ({
    media,
    get matches() {
      return matches
    },
    addEventListener: (_: string, listener: () => void) => listeners.add(listener),
    removeEventListener: (_: string, listener: () => void) => listeners.delete(listener),
  }))
  vi.stubGlobal('matchMedia', matchMedia)
  return {
    listeners,
    change(next: boolean) {
      matches = next
      listeners.forEach((listener) => {
        listener()
      })
    },
  }
}

describe('useMediaQuery', () => {
  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it('follows the query as the window resizes, and stops listening on unmount', () => {
    const media = stubMatchMedia(false)
    const { result, unmount } = renderHook(() => useMediaQuery('(min-width: 840px)'))
    expect(result.current).toBe(false)

    act(() => {
      media.change(true)
    })
    expect(result.current).toBe(true)

    unmount()
    expect(media.listeners.size).toBe(0)
  })

  it('reads false without matchMedia', () => {
    vi.stubGlobal('matchMedia', undefined)
    const { result } = renderHook(() => useMediaQuery('(min-width: 840px)'))

    expect(result.current).toBe(false)
  })
})
