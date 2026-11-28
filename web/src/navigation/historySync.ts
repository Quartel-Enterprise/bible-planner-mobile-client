import type { Navigation } from './model'

/** The part of window.history the sync uses, so tests can pass a fake. */
export interface BrowserHistory {
  readonly state: unknown
  pushState(state: unknown, unused: string): void
  replaceState(state: unknown, unused: string): void
  go(delta: number): void
}

const depthKey = 'biblePlannerDepth'

function readDepth(state: unknown): number | null {
  if (typeof state !== 'object' || state === null) return null
  const depth = (state as Record<string, unknown>)[depthKey]
  return typeof depth === 'number' && Number.isInteger(depth) && depth >= 0 ? depth : null
}

function stateWith(state: unknown, depth: number): Record<string, unknown> {
  const base = typeof state === 'object' && state !== null ? (state as Record<string, unknown>) : {}
  return { ...base, [depthKey]: depth }
}

/*
 * Why: the shared back stack is the source of truth, and the browser history follows it, so the browser's back and
 * forward buttons move through the same screens as the app's own back buttons. Each history entry the app adds
 * carries its depth (the stack's size minus one): a deeper stack pushes entries, a shallower one (the app popped it)
 * goes back in history, and a popstate the app didn't start pops or re-pushes the stack to the depth it landed on.
 * The URL never changes, so a reload starts from the main screen and rewinds the history to it.
 */
export class HistorySync {
  /** The depth of the history entry the browser shows. */
  private depth: number
  /** The depth a history.go the app started will land on, until its popstate arrives. */
  private pendingDepth: number | null = null
  private stackDepth = 0

  constructor(
    private readonly history: BrowserHistory,
    private readonly navigation: Navigation,
  ) {
    const depth = readDepth(history.state)
    if (depth === null) {
      history.replaceState(stateWith(history.state, 0), '')
      this.depth = 0
    } else {
      this.depth = depth
    }
  }

  /** The shared stack now has this many entries. */
  onStackSize(size: number) {
    this.stackDepth = Math.max(size - 1, 0)
    // Why: the history moves once the pending traversal lands; onPopState reconciles then.
    if (this.pendingDepth !== null) return
    if (this.stackDepth > this.depth) {
      for (let depth = this.depth + 1; depth <= this.stackDepth; depth++) {
        this.history.pushState(stateWith(null, depth), '')
      }
      this.depth = this.stackDepth
    } else if (this.stackDepth < this.depth) {
      this.pendingDepth = this.stackDepth
      this.history.go(this.stackDepth - this.depth)
    }
  }

  /** The browser moved to another history entry (its back or forward button, or a traversal the app started). */
  onPopState(state: unknown) {
    this.depth = readDepth(state) ?? 0
    if (this.pendingDepth !== null) {
      this.pendingDepth = null
      // Why: the stack may have changed while the traversal was on its way.
      this.onStackSize(this.stackDepth + 1)
      return
    }
    let size = this.stackDepth + 1
    while (size - 1 > this.depth) {
      const next = this.navigation.navigateBack()
      if (next >= size) break
      size = next
    }
    while (size - 1 < this.depth) {
      const next = this.navigation.navigateForward()
      if (next <= size) break
      size = next
    }
    // Why: when the stack couldn't follow (nothing left to go forward to), the history goes back to match it.
    this.onStackSize(size)
  }
}
