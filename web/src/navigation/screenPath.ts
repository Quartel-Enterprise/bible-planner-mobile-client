import { createContext, use, useEffect, useLayoutEffect, useMemo, useRef, useSyncExternalStore } from 'react'

import type { Navigation } from './model'

/*
 * Why: a screen inside the app's frame says where it is with a breadcrumb ("Plans / Day 87 / Judges 4") instead of a
 * back button, and its parents are the screens under it on the shared back stack. Only a screen knows its own name (a
 * day's number comes from its ViewModel), so each one that can be a parent names itself here, by its entry's id, and
 * the screen on top reads the names of the entries below it. A screen also leaves its own back event here: going back
 * one screen, from a breadcrumb or from a tab, then goes through its ViewModel, as its back button did, instead of
 * popping the stack under it.
 */
export class ScreenLabels {
  private labels: ReadonlyMap<string, string> = new Map()
  private readonly backs = new Map<string, () => void>()
  private readonly leavingBacks = new Set<string>()
  private readonly listeners = new Set<() => void>()

  readonly subscribe = (listener: () => void): (() => void) => {
    this.listeners.add(listener)
    return () => {
      this.listeners.delete(listener)
    }
  }

  readonly snapshot = (): ReadonlyMap<string, string> => this.labels

  /** Names the entry, or forgets its name when label is null. */
  set(id: string, label: string | null) {
    if ((this.labels.get(id) ?? null) === label) return
    const next = new Map(this.labels)
    if (label === null) next.delete(id)
    else next.set(id, label)
    this.labels = next
    for (const listener of this.listeners) listener()
  }

  /**
   * Keeps the entry's own back event, or forgets it when back is null. isSentOnAnyLeave says the event is also what
   * leaves the screen when the app goes further back than one screen (a tab, a crumb further up).
   */
  setBack(id: string, back: (() => void) | null, isSentOnAnyLeave = false) {
    this.leavingBacks.delete(id)
    if (back === null) {
      this.backs.delete(id)
      return
    }
    this.backs.set(id, back)
    if (isSentOnAnyLeave) this.leavingBacks.add(id)
  }

  /** Whether the entry's own back event is what leaves its screen however far back the app goes. */
  isSentOnAnyLeave(id: string): boolean {
    return this.leavingBacks.has(id)
  }

  /** The entry's own back event, if its screen left one. */
  back(id: string): (() => void) | undefined {
    return this.backs.get(id)
  }
}

/** What the app gives its screens to draw their breadcrumbs: the back stack's entries, their names and a way back. */
export interface ScreenPath {
  /** The ids of the back stack's entries, bottom first. */
  readonly ids: readonly string[]
  readonly labels: ScreenLabels
  /** Goes back until the entry is on top. */
  readonly popTo: (id: string) => void
}

/** Null outside the app (tests, a lone screen), where a screen has no parents. */
export const ScreenPathContext = createContext<ScreenPath | null>(null)

/*
 * Why: the app's ScreenLabels, the same object for the app's lifetime. A screen that only names itself reads it here
 * rather than from ScreenPathContext, which changes with every push and pop, so the screens NavigationHost keeps
 * mounted below (the main screen's whole plan) don't re-render on each change of the stack. Null outside the app.
 */
export const ScreenLabelsContext = createContext<ScreenLabels | null>(null)

/** The id of the back stack entry a screen is drawn for; null outside a NavigationHost. */
export const ScreenIdContext = createContext<string | null>(null)

/**
 * Names this screen for the breadcrumbs of the screens pushed over it; null while it has no name yet. onBack is the
 * screen's own back event, sent when the app goes back from it to the entry right under it. With isBackSentOnAnyLeave
 * it is sent when the app goes further back too, for a screen whose ViewModel must hear every way out the app draws
 * (the paywall, whose dismissal is a step of the purchase funnel).
 */
export function useScreenLabel(label: string | null, onBack?: () => void, isBackSentOnAnyLeave = false) {
  const labels = use(ScreenLabelsContext)
  const id = use(ScreenIdContext)
  const onBackRef = useRef(onBack)
  useEffect(() => {
    onBackRef.current = onBack
  })
  const hasBack = onBack !== undefined
  // Why: before the browser paints, so the screen on top never shows a name its parent has just changed (its tab).
  useLayoutEffect(() => {
    if (!labels || id === null) return
    labels.set(id, label)
  }, [labels, id, label])
  useEffect(() => {
    if (!labels || id === null || !hasBack) return
    labels.setBack(id, () => onBackRef.current?.(), isBackSentOnAnyLeave)
    return () => {
      labels.setBack(id, null)
    }
  }, [labels, id, hasBack, isBackSentOnAnyLeave])
  /*
   * Why: a layout effect too, so a screen that draws its name from another place in its tree (a study, once its first
   * state arrives) forgets the old one before the new one names it, not after, as a passive cleanup would.
   */
  useLayoutEffect(() => {
    if (!labels || id === null) return
    return () => {
      labels.set(id, null)
    }
  }, [labels, id])
}

/** A named screen under this one on the back stack. */
export interface ScreenParent {
  readonly id: string
  readonly label: string
  /** Goes back to it. */
  readonly open: () => void
}

const noLabels: ReadonlyMap<string, string> = new Map()
const subscribeToNothing = () => () => undefined
const snapshotOfNothing = () => noLabels

/** The named screens under this one, bottom first; none outside the app. */
export function useScreenParents(): readonly ScreenParent[] {
  const path = use(ScreenPathContext)
  const id = use(ScreenIdContext)
  const labels = useSyncExternalStore(
    path?.labels.subscribe ?? subscribeToNothing,
    path?.labels.snapshot ?? snapshotOfNothing,
  )
  return useMemo(() => {
    if (!path || id === null) return []
    const ownIndex = path.ids.indexOf(id)
    return path.ids.slice(0, Math.max(ownIndex, 0)).flatMap((parentId) => {
      const label = labels.get(parentId)
      if (label === undefined) return []
      return [
        {
          id: parentId,
          label,
          open: () => {
            path.popTo(parentId)
          },
        },
      ]
    })
  }, [path, id, labels])
}

/**
 * A way back to the entry right under this screen when that entry has no name for a breadcrumb (a screen outside the
 * frame, such as the annotations, or a dialog), so a framed screen opened from it still has a way back of its own. Null when
 * the breadcrumb already leads there, and outside the app.
 */
export function useUnnamedParentBack(): (() => void) | null {
  const path = use(ScreenPathContext)
  const id = use(ScreenIdContext)
  const labels = useSyncExternalStore(
    path?.labels.subscribe ?? subscribeToNothing,
    path?.labels.snapshot ?? snapshotOfNothing,
  )
  return useMemo(() => {
    if (!path || id === null) return null
    const parentId = path.ids[path.ids.indexOf(id) - 1]
    if (parentId === undefined || labels.has(parentId)) return null
    return () => {
      path.popTo(parentId)
    }
  }, [path, id, labels])
}

/**
 * Goes back until the entry at index of the back stack, whose entries' ids are given bottom first, is on top. One
 * screen back is the top screen's own back event when it left one, so its ViewModel hears it; anything else pops the
 * stack, stopping when a pop leaves it as it was (nothing left to pop). A top screen whose back is sent on any leave
 * gets it when the entry is further back too: its ViewModel pops it a moment later, so the function returns true to
 * say there is more to go back once that lands, for the caller to call it again with the new stack.
 */
export function goBackTo(
  navigation: Navigation,
  ids: readonly string[],
  index: number,
  labels: ScreenLabels,
): boolean {
  const topId = ids.at(-1)
  const steps = ids.length - 1 - index
  if (topId !== undefined && (steps === 1 || (steps > 1 && labels.isSentOnAnyLeave(topId)))) {
    const back = labels.back(topId)
    if (back) {
      back()
      return steps > 1
    }
  }
  let current = ids.length
  while (current > index + 1) {
    const next = navigation.navigateBack()
    if (next >= current) break
    current = next
  }
  return false
}
