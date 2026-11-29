import { describe, expect, it } from 'vitest'

import { messages } from '@/i18n/messages'
import { accountDetailsMessageText, lastLoginText, relativeTimeText } from './format'
import { anAccountInfo } from './testData'

const en = messages.en

describe('relativeTimeText', () => {
  it('words recent activity as the other UIs do', () => {
    expect(relativeTimeText({ kind: 'just_now', count: null, date: null }, en, 'en')).toBe('Active now')
    expect(relativeTimeText({ kind: 'minutes_ago', count: 5, date: null }, en, 'en')).toBe('5 min ago')
    expect(relativeTimeText({ kind: 'hours_ago', count: 1, date: null }, en, 'en')).toBe('1 hour ago')
    expect(relativeTimeText({ kind: 'hours_ago', count: 2, date: null }, messages['pt-BR'], 'pt-BR')).toBe('há 2 horas')
  })

  it('words older activity by its day', () => {
    const yesterday = { kind: 'older', count: null, date: { kind: 'yesterday', count: null, date: null } }
    const aDate = { kind: 'older', count: null, date: { kind: 'date', count: null, date: '2026-01-31' } }

    expect(relativeTimeText(yesterday, en, 'en')).toBe('Yesterday')
    expect(relativeTimeText(aDate, en, 'en')).toBe('Jan 31, 2026')
    expect(relativeTimeText({ kind: 'later', count: null, date: null }, en, 'en')).toBeNull()
  })
})

describe('lastLoginText', () => {
  it('joins the day and the time on a 24-hour clock, as Compose does, or shows the unknown mark', () => {
    expect(lastLoginText(anAccountInfo(), en, 'en')).toBe('Today, 14:05')
    expect(lastLoginText(anAccountInfo({ lastSignInDateTime: '2026-01-31T00:05:00' }), en, 'en')).toBe('Today, 00:05')
    expect(lastLoginText(anAccountInfo(), messages.es, 'es')).toBe('Hoy, 14:05')
    expect(lastLoginText(anAccountInfo({ lastSignInDateTime: null }), en, 'en')).toBe('—')
  })
})

describe('accountDetailsMessageText', () => {
  it('translates the keys it knows only', () => {
    expect(accountDetailsMessageText('device_signed_out', en.account)).toBe('Session ended on that device')
    expect(accountDetailsMessageText('toString', en.account)).toBeNull()
  })
})
