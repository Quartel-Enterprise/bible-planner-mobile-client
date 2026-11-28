import type { JsBookName } from 'bibleplanner-shared'
import { useMemo } from 'react'

import type { BookNames } from '@/lib/format'
import { useLoaded, type Loader } from './useLoaded'

/** Loads the names, calling back once; the shared library's loadBookNames, or a test's fake. */
export type BookNamesLoader = Loader<readonly Pick<JsBookName, 'id' | 'name'>[]>

/**
 * The 66 book names by BookId name, read once from the shared Compose resources (not copied into the web app). Empty
 * until they arrive, or if they fail to; the read is cancelled when the screen goes away.
 */
export function useBookNames(load: BookNamesLoader): BookNames {
  const names = useLoaded(load)
  return useMemo(() => new Map(names?.map((book) => [book.id, book.name])), [names])
}
