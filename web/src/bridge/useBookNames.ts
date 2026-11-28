import type { JsBookName } from 'bibleplanner-shared'
import { useEffect, useState } from 'react'

import type { Watch } from './usePresenter'

/** Loads the names, calling back once; the shared library's loadBookNames, or a test's fake. */
export type BookNamesLoader = (onLoaded: (names: readonly Pick<JsBookName, 'id' | 'name'>[]) => void) => Watch

const empty: ReadonlyMap<string, string> = new Map()

/**
 * The 66 book names by BookId name, read once from the shared Compose resources (not copied into the web app). Empty
 * until they arrive, or if they fail to; the read is cancelled when the screen goes away. A screen passes the shared
 * library's loadBookNames, which this module doesn't import, so its tests never load the library.
 */
export function useBookNames(load: BookNamesLoader): ReadonlyMap<string, string> {
  const [names, setNames] = useState(empty)
  useEffect(() => {
    const watch = load((loaded) => {
      setNames(new Map(loaded.map((book) => [book.id, book.name])))
    })
    return () => {
      watch.cancel()
    }
  }, [load])
  return names
}
