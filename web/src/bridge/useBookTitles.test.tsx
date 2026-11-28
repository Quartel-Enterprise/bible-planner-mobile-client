import { act, renderHook } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { useBookTitles, type BookTitlesLoader } from './useBookTitles'

type Titles = Parameters<Parameters<BookTitlesLoader>[0]>[0]

/** Stands in for the shared library's loadBookTitles: it keeps the callback until the test delivers the titles. */
function fakeLoader() {
  let deliver: Parameters<BookTitlesLoader>[0] | null = null
  const reads = vi.fn()
  const load: BookTitlesLoader = (onLoaded) => {
    reads()
    deliver = onLoaded
    return { cancel: () => undefined }
  }
  return {
    load,
    reads,
    deliver: async (titles: Titles) => {
      await act(async () => {
        deliver?.(titles)
        await Promise.resolve()
      })
    },
  }
}

describe('useBookTitles', () => {
  it('is null until the titles arrive, then keys them by group and testament', async () => {
    const loader = fakeLoader()
    const { result } = renderHook(() => useBookTitles(loader.load))

    expect(result.current).toBeNull()
    await loader.deliver({
      groups: [{ key: 'pentateuch', title: 'Pentateuch' }],
      testaments: [{ key: 'old', title: 'Old Testament' }],
    })

    expect(result.current?.groups.get('pentateuch')).toBe('Pentateuch')
    expect(result.current?.testaments.get('old')).toBe('Old Testament')
  })

  it('gives empty titles when the read failed and delivered none', async () => {
    const loader = fakeLoader()
    const { result } = renderHook(() => useBookTitles(loader.load))

    await loader.deliver({ groups: [], testaments: [] })

    expect(result.current?.groups.size).toBe(0)
    expect(result.current?.testaments.size).toBe(0)
  })

  it('reads the titles once across screens', async () => {
    const loader = fakeLoader()
    const first = renderHook(() => useBookTitles(loader.load))
    await loader.deliver({ groups: [{ key: 'acts', title: 'Acts' }], testaments: [] })
    first.unmount()

    const { result } = renderHook(() => useBookTitles(loader.load))

    expect(result.current?.groups.get('acts')).toBe('Acts')
    expect(loader.reads).toHaveBeenCalledOnce()
  })
})
