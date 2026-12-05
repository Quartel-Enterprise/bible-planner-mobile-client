import { createContext, use } from 'react'

import type { Messages } from '@/i18n/messages'

/** A main tab the web draws. */
export type TabKey = keyof Messages['tabs']

const tabKeys: ReadonlySet<string> = new Set<TabKey>(['plans', 'books', 'profile'])

/** Whether the web draws the tab the shared ViewModel lists under this key. */
export function isTabKey(key: string): key is TabKey {
  return tabKeys.has(key)
}

/*
 * The kinds of screen only one tab opens. A screen pushed over one of them (the reader over a day) came from that tab
 * too.
 */
const tabsByKind: ReadonlyMap<string, TabKey> = new Map([
  ['day', 'plans'],
  ['book_details', 'books'],
  ['annotations', 'profile'],
  ['release_notes', 'profile'],
])

/**
 * The tab the screens on the back stack were opened from, by their kinds, bottom first; undefined when none of them
 * belongs to one tab (the main screen alone, or under screens every tab opens).
 */
export function tabOwning(kinds: readonly string[]): TabKey | undefined {
  // Why: only the Plans tab's hero opens the reader right over the main screen, to resume a plan that is behind.
  if (kinds[0] === 'main' && kinds[1] === 'read') return 'plans'
  /*
   * Why: the lowest one decides, since a tab's screen can be pushed from another tab's flow (the reader's More options
   * opens the annotations over a day's reader), and the stack still belongs to the tab it started in.
   */
  for (const kind of kinds) {
    const tab = tabsByKind.get(kind)
    if (tab !== undefined) return tab
  }
  return undefined
}

/*
 * Why: the app's frame draws the tabs around every screen it holds, while the main screen draws the selected tab's
 * content, so the selected tab lives above both. The main screen also hears a switch right before it happens: the book
 * it has open belongs to the tab being left, so there is no place to come back to.
 */
export interface MainTabs {
  readonly currentKey: TabKey
  /** Registers what runs right before the user picks a tab in the navigation; returns what unregisters it. */
  readonly onBeforeTabSelect: (listener: () => void) => () => void
}

export const MainTabsContext = createContext<MainTabs | null>(null)

/** The selected main tab, from the app's frame. */
export function useMainTabs(): MainTabs {
  const tabs = use(MainTabsContext)
  if (!tabs) throw new Error('The main screen is drawn outside the app frame')
  return tabs
}
