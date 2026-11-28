import { describe, expect, it } from 'vitest'

import { messages } from '@/i18n/messages'
import { messageText, parseTimeInput, rowTitle, timeInputValue, versesText } from './format'
import { aRow, bookNames } from './testData'

const strings = messages.en.day

describe('rowTitle', () => {
  it('names a chapter with its book, and a whole book by its name', () => {
    expect(rowTitle(aRow({ chapterNumber: 3 }), bookNames)).toBe('Genesis 3')
    expect(rowTitle(aRow({ bookId: 'OBA', chapterNumber: null }), bookNames)).toBe('Obadiah')
  })
})

describe('versesText', () => {
  it('gives the verses of a partial chapter only', () => {
    expect(versesText(aRow({ startVerse: 4, endVerse: 9 }), strings)).toBe('Verses 4–9')
    expect(versesText(aRow({ startVerse: 4, endVerse: null }), strings)).toBeNull()
  })
})

describe('messageText', () => {
  it('translates the known messages and shows a written one as is', () => {
    expect(messageText({ key: 'nothing_to_delete', text: null }, strings)).toBe("There's nothing to delete yet")
    expect(messageText({ key: 'failed_to_toggle_chapter', text: null }, strings)).toBe(
      'Failed to toggle chapter read status',
    )
    expect(messageText({ key: 'text', text: 'Study ready' }, strings)).toBe('Study ready')
    expect(messageText({ key: 'unknown', text: null }, strings)).toBeNull()
  })
})

describe('time input', () => {
  it('pads the hour and minute, and reads them back', () => {
    expect(timeInputValue(7, 5)).toBe('07:05')
    expect(parseTimeInput('21:30')).toEqual({ hour: 21, minute: 30 })
    expect(parseTimeInput('21:30:15')).toEqual({ hour: 21, minute: 30 })
  })

  it('rejects an empty or impossible time', () => {
    expect(parseTimeInput('')).toBeNull()
    expect(parseTimeInput('24:00')).toBeNull()
  })
})
