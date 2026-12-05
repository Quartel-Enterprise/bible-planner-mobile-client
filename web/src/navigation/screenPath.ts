import { createContext, use, useEffect, useMemo, useSyncExternalStore } from 'react'

import type { Navigation } from './model'

/*
 * Why: a screen inside the app's frame says where it is with a breadcrumb ("Plans / Day 87 / Judges 4") instead of a
 * back button, and its parents are the screens under it on the shared back stack. Only a screen knows its own name (a
 * day's number comes from its ViewModel), so each one that can be a parent names itself here, by its entry's id, and
 * the screen on top reads the names of the entries below it.
 */
export class ScreenLabels {
  private labels: ReadonlyMap<string, string> = new Map()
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
}

/** What the app gives its screens to draw their breadcrumbs: the back stack's entries, their names and a way back. */
export interface ScreenPath {
  /** The ids of the back stack's entries, bottom first. */
  readonly ids: readonly string[]
  readonly labels: ScreenLabels
  /** Pops the back stack until the entry is on top. */
  readonly popTo: (id: string) => void
}

/** Null outside the app (tests, a lone screen), where a screen has no parents. */
export const ScreenPathContext = createContext<ScreenPath | null>(null)

/** The id of the back stack entry a screen is drawn for; null outside a NavigationHost. */
export const ScreenIdContext = createContext<string | null>(null)

/** Names this screen for the breadcrumbs of the screens pushed over it; null while it has no name yet. */
export function useScreenLabel(label: string | null) {
  const path = use(ScreenPathContext)
  const id = use(ScreenIdContext)
  const labels = path?.labels
  useEffect(() => {
    if (!labels || id === null) return
    labels.set(id, label)
  }, [labels, id, label])
  useEffect(() => {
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
  /** Whether it is the entry right under this screen, the one this screen's own back event returns to. */
  readonly isDirect: boolean
  /** Pops the back stack until it is on top. */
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
    return path.ids.slice(0, Math.max(ownIndex, 0)).flatMap((parentId, index) => {
      const label = labels.get(parentId)
      if (label === undefined) return []
      return [
        {
          id: parentId,
          label,
          isDirect: index === ownIndex - 1,
          open: () => {
            path.popTo(parentId)
          },
        },
      ]
    })
  }, [path, id, labels])
}

/**
 * Pops the back stack, which has size entries, until the entry at index is on top. It stops when a pop leaves the
 * stack as it was (nothing left to pop), and returns the stack's new size.
 */
export function popToIndex(navigation: Navigation, size: number, index: number): number {
  let current = size
  while (current > index + 1) {
    const next = navigation.navigateBack()
    if (next >= current) break
    current = next
  }
  return current
}
