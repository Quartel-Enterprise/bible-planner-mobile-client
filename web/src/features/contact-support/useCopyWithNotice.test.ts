import { act, renderHook } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { useCopyWithNotice } from './useCopyWithNotice'

describe('useCopyWithNotice', () => {
  it('says the text was copied once the browser copied it', async () => {
    const copy = vi.fn<(text: string) => Promise<boolean>>().mockResolvedValue(true)
    const { result } = renderHook(() => useCopyWithNotice(2000, copy))

    await act(async () => {
      result.current[1]('support@example.com')
      await Promise.resolve()
    })

    expect(copy).toHaveBeenCalledWith('support@example.com')
    expect(result.current[0]).toBe(true)
  })

  it('says nothing when the browser refused the copy', async () => {
    const copy = vi.fn<(text: string) => Promise<boolean>>().mockResolvedValue(false)
    const { result } = renderHook(() => useCopyWithNotice(2000, copy))

    await act(async () => {
      result.current[1]('support@example.com')
      await Promise.resolve()
    })

    expect(result.current[0]).toBe(false)
  })
})
