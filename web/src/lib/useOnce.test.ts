import { renderHook } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { useOnce } from './useOnce'

describe('useOnce', () => {
  it('runs only the first action, across renders', () => {
    const first = vi.fn<() => void>()
    const second = vi.fn<() => void>()
    const { result, rerender } = renderHook(() => useOnce())

    result.current(first)
    rerender()
    result.current(second)

    expect(first).toHaveBeenCalledOnce()
    expect(second).not.toHaveBeenCalled()
  })

  it('gives each component its own runner', () => {
    const action = vi.fn<() => void>()
    const one = renderHook(() => useOnce())
    const other = renderHook(() => useOnce())

    one.result.current(action)
    other.result.current(action)

    expect(action).toHaveBeenCalledTimes(2)
  })
})
