import { describe, expect, it } from 'vitest'

import { isTabKey, tabOwning } from './mainTabs'

describe('isTabKey', () => {
  it('knows the tabs the web draws', () => {
    expect(['plans', 'books', 'profile', 'more'].map(isTabKey)).toEqual([true, true, true, false])
  })
})

describe('tabOwning', () => {
  it('belongs to no tab with the main screen alone', () => {
    expect(tabOwning(['main'])).toBeUndefined()
  })

  it('gives a day, and what is pushed over it, to the Plans tab', () => {
    expect(tabOwning(['main', 'day'])).toBe('plans')
    expect(tabOwning(['main', 'day', 'read', 'reader_appearance'])).toBe('plans')
  })

  it('gives a book, and the reader opened from it, to the Books tab', () => {
    expect(tabOwning(['main', 'book_details'])).toBe('books')
    expect(tabOwning(['main', 'book_details', 'read'])).toBe('books')
  })

  it('gives the annotations, and the reader opened from one, to the Profile tab', () => {
    expect(tabOwning(['main', 'annotations', 'read'])).toBe('profile')
  })

  it('keeps the annotations the reader opens in the tab the reader was opened from', () => {
    expect(tabOwning(['main', 'day', 'read', 'annotations'])).toBe('plans')
    expect(tabOwning(['main', 'book_details', 'read', 'annotations'])).toBe('books')
    expect(tabOwning(['main', 'read', 'annotations'])).toBe('plans')
  })

  it('gives the release notes to the Profile tab', () => {
    expect(tabOwning(['main', 'release_notes'])).toBe('profile')
  })

  it('gives the reader the hero opens right over the main screen to the Plans tab', () => {
    expect(tabOwning(['main', 'read'])).toBe('plans')
    expect(tabOwning(['main', 'read', 'chapter_study'])).toBe('plans')
  })

  it('belongs to no tab under screens every tab opens', () => {
    expect(tabOwning(['main', 'paywall'])).toBeUndefined()
  })
})
