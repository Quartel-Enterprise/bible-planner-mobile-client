import { describe, expect, it } from 'vitest'

import { messages } from '@/i18n/messages'
import { canSend, groupTitle, relativeTimeText } from './format'
import type { ChatConversationGroup } from './model'

const en = messages.en.chat
const pt = messages['pt-BR'].chat
const dates = messages.en.releaseNotes.relativeDate

function aGroup(bucket: string, month: number | null = null, year: number | null = null): ChatConversationGroup {
  return { bucket, month, year, conversations: [] }
}

describe('groupTitle', () => {
  it('names the recent buckets', () => {
    expect(groupTitle(aGroup('today'), en, 'en', 2026)).toBe('Today')
    expect(groupTitle(aGroup('yesterday'), en, 'en', 2026)).toBe('Yesterday')
    expect(groupTitle(aGroup('last_7_days'), en, 'en', 2026)).toBe('Last 7 days')
  })

  it('names a month of this year alone, and one of another year with its year', () => {
    expect(groupTitle(aGroup('month', 9, 2026), en, 'en', 2026)).toBe('September')
    expect(groupTitle(aGroup('month', 9, 2025), en, 'en', 2026)).toBe('September 2025')
    expect(groupTitle(aGroup('month', 9, 2025), pt, 'pt-BR', 2026)).toBe('Setembro de 2025')
  })

  it('shows an unknown bucket as its key', () => {
    expect(groupTitle(aGroup('someday'), en, 'en', 2026)).toBe('someday')
  })
})

describe('relativeTimeText', () => {
  it('words the last day in minutes and hours', () => {
    expect(relativeTimeText({ kind: 'just_now', count: null, date: null }, en, dates, 'en')).toBe('Active now')
    expect(relativeTimeText({ kind: 'minutes_ago', count: 5, date: null }, en, dates, 'en')).toBe('5 min ago')
    expect(relativeTimeText({ kind: 'hours_ago', count: 1, date: null }, en, dates, 'en')).toBe('1 hour ago')
    expect(relativeTimeText({ kind: 'hours_ago', count: 3, date: null }, en, dates, 'en')).toBe('3 hours ago')
  })

  it('words older times as relative dates', () => {
    const date = { kind: 'days_ago', count: 3, date: null }

    expect(relativeTimeText({ kind: 'older', count: null, date }, en, dates, 'en')).toBe('3 days ago')
    expect(relativeTimeText({ kind: 'older', count: null, date: null }, en, dates, 'en')).toBeNull()
    expect(relativeTimeText({ kind: 'later', count: null, date: null }, en, dates, 'en')).toBeNull()
  })
})

describe('canSend', () => {
  it('sends a question with text while no answer streams', () => {
    expect(canSend('Why?', false)).toBe(true)
    expect(canSend('   ', false)).toBe(false)
    expect(canSend('Why?', true)).toBe(false)
  })
})
