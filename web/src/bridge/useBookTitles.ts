import type { JsBookTitle } from 'bibleplanner-shared'
import { useMemo } from 'react'

import { useLoaded, type Loader } from './useLoaded'

type Title = Pick<JsBookTitle, 'key' | 'title'>

/** Loads the titles, calling back once; the shared library's loadBookTitles, or a test's fake. */
export type BookTitlesLoader = Loader<{ readonly groups: readonly Title[]; readonly testaments: readonly Title[] }>

/** Book group titles by group key ("pentateuch") and testament titles by testament key ("old", "new"). */
export interface BookTitles {
  readonly groups: ReadonlyMap<string, string>
  readonly testaments: ReadonlyMap<string, string>
}

function byKey(titles: readonly Title[]): ReadonlyMap<string, string> {
  return new Map(titles.map((title) => [title.key, title.title]))
}

/**
 * The group and testament titles, read once from the shared Compose resources like the book names: null until they
 * arrive, and empty maps if they fail to.
 */
export function useBookTitles(load: BookTitlesLoader): BookTitles | null {
  const titles = useLoaded(load)
  return useMemo(
    () => (titles ? { groups: byKey(titles.groups), testaments: byKey(titles.testaments) } : null),
    [titles],
  )
}
