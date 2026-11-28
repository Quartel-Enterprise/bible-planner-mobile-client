import { act, renderHook } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { useTransientFlag } from './useTransientFlag'

describe('useTransientFlag', () => {
  beforeEach(() => {
    vi.useFakeTimers()
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('is off until shown, then on for its duration', () => {
    const { result } = renderHook(() => useTransientFlag(2000))
    expect(result.current[0]).toBe(false)

    act(() => {
      result.current[1]()
    })
    expect(result.current[0]).toBe(true)

    act(() => {
      vi.advanceTimersByTime(2000)
    })
    expect(result.current[0]).toBe(false)
  })

  it('starts the duration over when shown again', () => {
    const { result } = renderHook(() => useTransientFlag(2000))

    act(() => {
      result.current[1]()
      vi.advanceTimersByTime(1500)
      result.current[1]()
      vi.advanceTimersByTime(1500)
    })

    expect(result.current[0]).toBe(true)
  })

  it('stops its timer when the component goes away', () => {
    const { result, unmount } = renderHook(() => useTransientFlag(2000))
    act(() => {
      result.current[1]()
    })

    unmount()

    expect(vi.getTimerCount()).toBe(0)
  })
})
