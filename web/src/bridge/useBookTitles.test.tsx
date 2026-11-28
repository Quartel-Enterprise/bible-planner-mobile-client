import { act, renderHook } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { useBookTitles, type BookTitlesLoader } from './useBookTitles'

type Titles = Parameters<Parameters<BookTitlesLoader>[0]>[0]

/** Stands in for the shared library's loadBookTitles: it keeps the callback until the test delivers the titles. */
function fakeLoader() {
  let deliver: Parameters<BookTitlesLoader>[0] | null = null
  const cancel = vi.fn()
  const load: BookTitlesLoader = (onLoaded) => {
    deliver = onLoaded
    return { cancel }
  }
  return {
    load,
    cancel,
    deliver: (titles: Titles) => {
      act(() => {
        deliver?.(titles)
      })
    },
  }
}

describe('useBookTitles', () => {
  it('is null until the titles arrive, then keys them by group and testament', () => {
    const loader = fakeLoader()
    const { result } = renderHook(() => useBookTitles(loader.load))

    expect(result.current).toBeNull()
    loader.deliver({
      groups: [{ key: 'pentateuch', title: 'Pentateuch' }],
      testaments: [{ key: 'old', title: 'Old Testament' }],
    })

    expect(result.current?.groups.get('pentateuch')).toBe('Pentateuch')
    expect(result.current?.testaments.get('old')).toBe('Old Testament')
  })

  it('gives empty titles when the read failed and delivered none', () => {
    const loader = fakeLoader()
    const { result } = renderHook(() => useBookTitles(loader.load))

    loader.deliver({ groups: [], testaments: [] })

    expect(result.current?.groups.size).toBe(0)
    expect(result.current?.testaments.size).toBe(0)
  })

  it('cancels the read on unmount', () => {
    const loader = fakeLoader()
    const { unmount } = renderHook(() => useBookTitles(loader.load))

    unmount()

    expect(loader.cancel).toHaveBeenCalledOnce()
  })
})
