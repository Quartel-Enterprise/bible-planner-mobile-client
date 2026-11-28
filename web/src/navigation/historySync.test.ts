import { beforeEach, describe, expect, it } from 'vitest'

import { HistorySync, type BrowserHistory } from './historySync'
import type { Navigation } from './model'

/** A browser history of same-page entries; go() records the traversal, which a test lands with land(). */
class FakeHistory implements BrowserHistory {
  entries: unknown[]
  index = 0
  traversals: number[] = []

  constructor(state: unknown = null) {
    this.entries = [state]
  }

  get state(): unknown {
    return this.entries[this.index]
  }

  pushState(state: unknown) {
    this.entries = [...this.entries.slice(0, this.index + 1), state]
    this.index++
  }

  replaceState(state: unknown) {
    this.entries[this.index] = state
  }

  go(delta: number) {
    this.traversals.push(delta)
  }

  /** The browser moves by delta (its own button, or the traversal go() asked for) and returns the popstate's state. */
  move(delta: number): unknown {
    this.index += delta
    return this.state
  }
}

/** A shared back stack of a size, with as many entries to go forward to as it popped. */
class FakeStack implements Navigation {
  forward = 0

  constructor(public size = 1) {}

  navigateBack(): number {
    if (this.size > 1) {
      this.size--
      this.forward++
    }
    return this.size
  }

  navigateForward(): number {
    if (this.forward > 0) {
      this.forward--
      this.size++
    }
    return this.size
  }
}

describe('HistorySync', () => {
  let history: FakeHistory
  let stack: FakeStack
  let sync: HistorySync

  beforeEach(() => {
    history = new FakeHistory({ other: 'kept' })
    stack = new FakeStack()
    sync = new HistorySync(history, stack)
    sync.onStackSize(1)
  })

  it('marks the page entry as the main screen, keeping its other state', () => {
    expect(history.state).toEqual({ other: 'kept', biblePlannerDepth: 0 })
    expect(history.entries).toHaveLength(1)
  })

  it('adds an entry for each screen pushed', () => {
    sync.onStackSize(3)

    expect(history.entries).toHaveLength(3)
    expect(history.state).toEqual({ biblePlannerDepth: 2 })
  })

  it('pops the stack when the browser goes back', () => {
    stack.size = 3
    sync.onStackSize(3)

    sync.onPopState(history.move(-2))

    expect(stack.size).toBe(1)
    expect(history.traversals).toEqual([])
  })

  it('goes back in history when the app pops the stack, ignoring the popstate it causes', () => {
    stack.size = 2
    sync.onStackSize(2)

    stack.size = 1
    sync.onStackSize(1)
    expect(history.traversals).toEqual([-1])
    sync.onPopState(history.move(-1))

    expect(stack.size).toBe(1)
    expect(history.traversals).toEqual([-1])
  })

  it('catches up with a push made while its own traversal was on the way', () => {
    sync.onStackSize(2)
    sync.onStackSize(1)
    sync.onStackSize(2)
    expect(history.entries).toHaveLength(2)

    sync.onPopState(history.move(-1))

    expect(history.index).toBe(1)
    expect(history.entries).toHaveLength(2)
  })

  it('pushes the popped screen again when the browser goes forward', () => {
    stack.size = 2
    sync.onStackSize(2)
    sync.onPopState(history.move(-1))
    expect(stack.size).toBe(1)

    sync.onPopState(history.move(1))

    expect(stack.size).toBe(2)
    expect(history.traversals).toEqual([])
  })

  it('goes back again when the stack has nothing to go forward to', () => {
    sync.onStackSize(2)
    sync.onPopState(history.move(-1))
    stack.forward = 0

    sync.onPopState(history.move(1))

    expect(stack.size).toBe(1)
    expect(history.traversals).toEqual([-1])
  })

  it('rewinds the history a reload left deeper than the stack it starts with', () => {
    const reloaded = new FakeHistory({ biblePlannerDepth: 2 })
    const reloadedSync = new HistorySync(reloaded, new FakeStack())

    reloadedSync.onStackSize(1)

    expect(reloaded.traversals).toEqual([-2])
  })
})
