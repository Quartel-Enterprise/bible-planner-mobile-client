import { describe, expect, it } from 'vitest'

import { messages } from '@/i18n/messages'
import { formatPlanDate, parsePlanDate } from '@/lib/format'
import { formatProgress, motivationText, readingLabel } from './format'
import { bookNames } from './testData'

const strings = messages.en.readingPlan

describe('readingLabel', () => {
  it('joins the passages with their book names and chapters', () => {
    expect(
      readingLabel(
        [
          { bookId: 'GEN', chapterRanges: '1-3' },
          { bookId: 'EXO', chapterRanges: null },
        ],
        bookNames,
      ),
    ).toBe('Genesis 1-3, Exodus')
  })

  it('falls back to the book id while the names are missing', () => {
    expect(readingLabel([{ bookId: 'PSA', chapterRanges: '23' }], new Map())).toBe('PSA 23')
  })
})

describe('planned dates', () => {
  it('reads an ISO date as that calendar day', () => {
    expect(parsePlanDate('2026-02-28')?.toISOString()).toBe('2026-02-28T00:00:00.000Z')
  })

  it('rejects what is not an ISO date', () => {
    expect(parsePlanDate('28/02/2026')).toBeNull()
  })

  it('formats in the locale without a time zone moving the day', () => {
    expect(formatPlanDate('2026-01-01', 'es', { day: 'numeric', month: 'long' })).toBe('1 de enero')
    expect(formatPlanDate(null, 'en', { day: 'numeric' })).toBeNull()
  })
})

describe('formatProgress', () => {
  it('formats the share from 0 to 100 as a percentage', () => {
    expect(formatProgress(33.333, 'en')).toBe('33.33%')
    expect(formatProgress(0, 'en')).toBe('0%')
  })
})

describe('motivationText', () => {
  it('names the only book left', () => {
    expect(motivationText({ key: 'milestone_only_one_left', bookId: 'RUT' }, strings, bookNames)).toBe(
      'Only Ruth left to go.',
    )
  })

  it('reads a known message', () => {
    expect(motivationText({ key: 'streak_7', bookId: null }, strings, bookNames)).toBe(
      "A whole week. You're consistent!",
    )
  })

  it('falls back to the first message for a key it does not know', () => {
    expect(motivationText({ key: 'something_new', bookId: null }, strings, bookNames)).toBe(
      'Every journey starts with one page.',
    )
  })
})
