import { act, renderHook } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { useBookNames, type BookNamesLoader } from './useBookNames'

/** Stands in for the shared library's loadBookNames: it keeps the callback until the test delivers the names. */
function fakeLoader() {
  let deliver: Parameters<BookNamesLoader>[0] | null = null
  const reads = vi.fn()
  const load: BookNamesLoader = (onLoaded) => {
    reads()
    deliver = onLoaded
    return { cancel: () => undefined }
  }
  return {
    load,
    reads,
    deliver: async (names: { id: string; name: string }[]) => {
      await act(async () => {
        deliver?.(names)
        await Promise.resolve()
      })
    },
  }
}

describe('useBookNames', () => {
  it('is empty until the names arrive, then keys them by book id', async () => {
    const loader = fakeLoader()
    const { result } = renderHook(() => useBookNames(loader.load))

    expect(result.current.size).toBe(0)
    await loader.deliver([
      { id: 'GEN', name: 'Genesis' },
      { id: 'EXO', name: 'Exodus' },
    ])

    expect(result.current.get('GEN')).toBe('Genesis')
    expect(result.current.get('EXO')).toBe('Exodus')
  })

  it('reads the names once, and a later screen starts from them', async () => {
    const loader = fakeLoader()
    const first = renderHook(() => useBookNames(loader.load))
    await loader.deliver([{ id: 'GEN', name: 'Genesis' }])
    first.unmount()

    const { result } = renderHook(() => useBookNames(loader.load))

    expect(result.current.get('GEN')).toBe('Genesis')
    expect(loader.reads).toHaveBeenCalledOnce()
  })

  it('shares a read still running with a screen mounted meanwhile', async () => {
    const loader = fakeLoader()
    const first = renderHook(() => useBookNames(loader.load))
    first.unmount()
    const { result } = renderHook(() => useBookNames(loader.load))

    await loader.deliver([{ id: 'GEN', name: 'Genesis' }])

    expect(result.current.get('GEN')).toBe('Genesis')
    expect(loader.reads).toHaveBeenCalledOnce()
  })

  it('takes names a loader delivers at once', async () => {
    const load: BookNamesLoader = (onLoaded) => {
      onLoaded([{ id: 'RUT', name: 'Ruth' }])
      return { cancel: () => undefined }
    }
    const { result } = renderHook(() => useBookNames(load))

    await act(async () => {
      await Promise.resolve()
    })

    expect(result.current.get('RUT')).toBe('Ruth')
  })
})
