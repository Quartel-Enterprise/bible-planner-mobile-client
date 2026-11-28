import { useEffect, useState } from 'react'

import type { Watch } from './usePresenter'

/** Reads something once from the shared library, calling back with it; a loader such as loadBookNames, or a fake. */
export type Loader<T> = (onLoaded: (value: T) => void) => Watch

/**
 * The value a shared loader delivers once (null until it does), read when the screen appears and cancelled when it
 * goes away. A screen passes the shared library's loader, which this module doesn't import, so its tests never load
 * the library.
 */
export function useLoaded<T>(load: Loader<T>): T | null {
  const [value, setValue] = useState<T | null>(null)
  useEffect(() => {
    const watch = load((loaded) => {
      setValue(() => loaded)
    })
    return () => {
      watch.cancel()
    }
  }, [load])
  return value
}
