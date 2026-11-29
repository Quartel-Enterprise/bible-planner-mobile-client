import { describe, expect, it } from 'vitest'

import { messages } from '@/i18n/messages'
import { chapterPhases, keyVerseCaption, keyVerseLabel, studiedChapter } from './format'
import { aChapterStudyState } from './testData'

const strings = messages.en.study
const bookNames = new Map([['JHN', 'John']])

describe('chapter study format', () => {
  it('names the chapter, also in the first phase', () => {
    const chapter = studiedChapter(aChapterStudyState(), bookNames)

    expect(chapter).toBe('John 3')
    expect(chapterPhases(chapter, strings)[0]).toBe('Reading John 3')
    expect(chapterPhases(chapter, strings)).toHaveLength(4)
  })

  it('labels the key verse by chapter and verses', () => {
    const keyVerse = { verses: '16-17', note: '', text: null }

    expect(keyVerseLabel(aChapterStudyState(), keyVerse, strings)).toBe('KEY VERSE · 3:16-17')
  })

  it('adds the note to the caption only when there is one', () => {
    const state = aChapterStudyState()

    expect(keyVerseCaption(state, { verses: '16', note: ' ', text: null }, bookNames, strings)).toBe('John 3:16')
    expect(keyVerseCaption(state, { verses: '16', note: 'Love', text: null }, bookNames, strings)).toBe(
      'John 3:16 · Love',
    )
  })
})
