import { describe, expect, it } from 'vitest'

import type { Route } from './model'
import { shownScreenIndex, topScreenIndex } from './stackLayout'

function aStack(...kinds: string[]): Route[] {
  return kinds.map((kind, index) => ({ id: String(index), kind, day: null, deleteNotes: null }))
}

describe('topScreenIndex', () => {
  it('is the last entry that is not a dialog', () => {
    expect(topScreenIndex(aStack('main', 'day', 'delete_notes'))).toBe(1)
    expect(topScreenIndex(aStack())).toBe(-1)
  })
})

describe('shownScreenIndex', () => {
  it('is the top screen', () => {
    expect(shownScreenIndex(aStack('main', 'day'))).toBe(1)
    expect(shownScreenIndex(aStack('main', 'theme'))).toBe(0)
  })

  it('is the main screen while a book is drawn inside it', () => {
    expect(shownScreenIndex(aStack('main', 'book_details'))).toBe(0)
  })

  it('is the screen pushed over a book', () => {
    expect(shownScreenIndex(aStack('main', 'book_details', 'read'))).toBe(2)
  })

  it('is nothing for an empty stack', () => {
    expect(shownScreenIndex(aStack())).toBe(-1)
  })
})
