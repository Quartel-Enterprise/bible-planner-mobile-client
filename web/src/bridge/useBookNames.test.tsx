import { act, renderHook } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { useBookNames, type BookNamesLoader } from './useBookNames'

/** Stands in for the shared library's loadBookNames: it keeps the callback until the test delivers the names. */
function fakeLoader() {
  let deliver: Parameters<BookNamesLoader>[0] | null = null
  const cancel = vi.fn()
  const load: BookNamesLoader = (onLoaded) => {
    deliver = onLoaded
    return { cancel }
  }
  return {
    load,
    cancel,
    deliver: (names: { id: string; name: string }[]) => {
      act(() => {
        deliver?.(names)
      })
    },
  }
}

describe('useBookNames', () => {
  it('is empty until the names arrive, then keys them by book id', () => {
    const loader = fakeLoader()
    const { result } = renderHook(() => useBookNames(loader.load))

    expect(result.current.size).toBe(0)
    loader.deliver([
      { id: 'GEN', name: 'Genesis' },
      { id: 'EXO', name: 'Exodus' },
    ])

    expect(result.current.get('GEN')).toBe('Genesis')
    expect(result.current.get('EXO')).toBe('Exodus')
  })

  it('cancels the read on unmount', () => {
    const loader = fakeLoader()
    const { unmount } = renderHook(() => useBookNames(loader.load))

    unmount()

    expect(loader.cancel).toHaveBeenCalledOnce()
  })
})
