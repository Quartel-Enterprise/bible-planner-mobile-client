import { act, renderHook } from '@testing-library/react'
import { describe, expect, it } from 'vitest'

import { useSnackbarMessage } from './useSnackbarMessage'

describe('useSnackbarMessage', () => {
  it('starts with no message', () => {
    const { result } = renderHook(() => useSnackbarMessage())

    expect(result.current[0]).toBeNull()
  })

  it('gives each shown text a new id, even a repeated one', () => {
    const { result } = renderHook(() => useSnackbarMessage())

    act(() => {
      result.current[1]('Saved')
    })
    const first = result.current[0]
    act(() => {
      result.current[1]('Saved')
    })

    expect(first?.text).toBe('Saved')
    expect(result.current[0]?.text).toBe('Saved')
    expect(result.current[0]?.id).not.toBe(first?.id)
  })

  it('clears the message on dismiss, keeping show and dismiss the same functions', () => {
    const { result } = renderHook(() => useSnackbarMessage())
    const [, show, dismiss] = result.current

    act(() => {
      show('Saved')
    })
    act(() => {
      dismiss()
    })

    expect(result.current[0]).toBeNull()
    expect(result.current[1]).toBe(show)
    expect(result.current[2]).toBe(dismiss)
  })
})
