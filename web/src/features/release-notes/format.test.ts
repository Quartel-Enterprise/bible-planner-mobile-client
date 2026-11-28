import { describe, expect, it } from 'vitest'

import { messages } from '@/i18n/messages'
import { relativeDateText, tabTitle } from './format'

const en = messages.en.releaseNotes

function aDate(kind: string, count: number | null = null, date: string | null = null) {
  return { kind, count, date }
}

describe('relativeDateText', () => {
  it('words the days around today', () => {
    expect(relativeDateText(aDate('today'), en, 'en')).toBe('Today')
    expect(relativeDateText(aDate('yesterday'), en, 'en')).toBe('Yesterday')
    expect(relativeDateText(aDate('tomorrow'), en, 'en')).toBe('Tomorrow')
  })

  it('counts the days, weeks and months ago, in the plural the count takes', () => {
    expect(relativeDateText(aDate('days_ago', 3), en, 'en')).toBe('3 days ago')
    expect(relativeDateText(aDate('weeks_ago', 1), en, 'en')).toBe('1 week ago')
    expect(relativeDateText(aDate('months_ago', 5), en, 'en')).toBe('5 months ago')
    expect(relativeDateText(aDate('last_week'), en, 'en')).toBe('Last week')
    expect(relativeDateText(aDate('last_month'), en, 'en')).toBe('Last month')
  })

  it('writes an older date in the locale', () => {
    expect(relativeDateText(aDate('date', null, '2026-01-31'), en, 'en')).toBe('Jan 31, 2026')
    expect(relativeDateText(aDate('days_ago', 2), messages.es.releaseNotes, 'es')).toBe('Hace 2 días')
  })

  it('leaves out a kind it does not know, or a date it cannot read', () => {
    expect(relativeDateText(aDate('next_year'), en, 'en')).toBeNull()
    expect(relativeDateText(aDate('date', null, 'soon'), en, 'en')).toBeNull()
  })
})

describe('tabTitle', () => {
  it('titles the known tabs and shows an unknown key as itself', () => {
    expect(tabTitle('past_versions', en)).toBe('Past Versions')
    expect(tabTitle('beta', en)).toBe('beta')
  })
})
