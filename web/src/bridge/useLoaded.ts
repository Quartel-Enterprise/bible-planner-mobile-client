import { useEffect, useState } from 'react'

import type { Watch } from './usePresenter'

/** Reads something once from the shared library, calling back with it; a loader such as loadBookNames, or a fake. */
export type Loader<T> = (onLoaded: (value: T) => void) => Watch

interface Read<T> {
  readonly promise: Promise<T>
  /** Set once the read delivers, so a screen mounted later starts from it without waiting a render. */
  delivered?: { readonly value: T }
}

/*
 * Why: the names and titles don't change while the page is open (they follow the browser's language, not the app
 * language setting, until step 4 of the native UI migration), so each loader is read once per page instead of on every
 * tab switch. Keyed by the loader itself, so a test's fake loader
 * gets its own read.
 */
const reads = new WeakMap<Loader<unknown>, Read<unknown>>()

function readOnce<T>(load: Loader<T>): Read<T> {
  const cached = reads.get(load) as Read<T> | undefined
  if (cached) return cached
  let resolve: (value: T) => void = () => undefined
  const read: Read<T> = {
    promise: new Promise<T>((onResolve) => {
      resolve = onResolve
    }),
  }
  reads.set(load, read)
  // Why: outside the Promise executor, so a loader that delivers at once finds the record already there.
  load((value) => {
    read.delivered = { value }
    resolve(value)
  })
  return read
}

/**
 * The value a shared loader delivers once (null until it does). The first screen that asks starts the read, and
 * every later one reuses it. A screen passes the shared library's loader, which this module doesn't import, so its
 * tests never load the library.
 */
export function useLoaded<T>(load: Loader<T>): T | null {
  const [value, setValue] = useState<T | null>(() => {
    const delivered = reads.get(load)?.delivered as { value: T } | undefined
    return delivered ? delivered.value : null
  })
  useEffect(() => {
    let isMounted = true
    void readOnce(load).promise.then((loaded) => {
      if (isMounted) setValue(() => loaded)
    })
    return () => {
      isMounted = false
    }
  }, [load])
  return value
}
