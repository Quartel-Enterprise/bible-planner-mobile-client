import { describe, expect, it } from 'vitest'

import { messages } from '@/i18n/messages'
import { ctaTitle, dayLabel, headlineTexts, messageText, quotaHint } from './format'
import type { DayReadingCompleteState, StudyCta } from './model'

const strings = messages.en.dayReadingComplete

function aState(overrides: Partial<DayReadingCompleteState> = {}): DayReadingCompleteState {
  return {
    timing: 'on_time',
    plannedReadDate: '2026-03-03',
    passages: [{ bookId: 'GEN', chapterRanges: '1-3' }],
    chapterCount: 3,
    cta: null,
    ...overrides,
  }
}

function aCta(overrides: Partial<StudyCta> = {}): StudyCta {
  return { kind: 'pro', remaining: 0, limit: 0, isRewardedUnlockOffered: false, ...overrides }
}

describe('dayLabel', () => {
  it('calls the reading today when it is on time', () => {
    expect(dayLabel(aState(), 'en')).toBeNull()
  })

  it('names the planned day of an overdue or early reading in the locale', () => {
    expect(dayLabel(aState({ timing: 'overdue' }), 'en')).toBe('March 3')
    expect(dayLabel(aState({ timing: 'early' }), 'pt-BR')).toBe('3 de março')
  })

  it('falls back to today without a planned date', () => {
    expect(dayLabel(aState({ timing: 'overdue', plannedReadDate: null }), 'en')).toBeNull()
  })
})

describe('headlineTexts', () => {
  it('words today’s reading with its passages', () => {
    const texts = headlineTexts(aState(), 'Genesis 1-3', null, 'en', strings)

    expect(texts.kicker).toBe('TODAY’S READING COMPLETE')
    expect(texts.title).toBe('You finished Genesis 1-3')
    expect(texts.body).toContain('brings the 3 passages together')
    expect(texts.cardTitle).toBe('Daily study')
  })

  it('words a caught up day by its date', () => {
    const texts = headlineTexts(aState({ timing: 'overdue', chapterCount: 1 }), 'Genesis 1', 'March 3', 'en', strings)

    expect(texts.kicker).toBe('READING FOR MARCH 3 COMPLETE')
    expect(texts.title).toBe('You caught up on March 3')
    expect(texts.body).toContain('a reading that was overdue. That day’s study brings the passage together')
    expect(texts.cardTitle).toBe('Study for March 3')
  })

  it('words a day read ahead', () => {
    const texts = headlineTexts(aState({ timing: 'early' }), 'Genesis 1-3', 'March 3', 'en', strings)

    expect(texts.title).toBe('You got ahead to March 3')
    expect(texts.body).toContain('a reading you got ahead on')
  })
})

describe('ctaTitle', () => {
  it('offers to generate while free analyses are left', () => {
    expect(ctaTitle(aCta({ kind: 'free_with_quota' }), true, strings)).toBe('Generate Today’s Study')
    expect(ctaTitle(aCta({ kind: 'free_with_quota' }), false, strings)).toBe('Generate That Day’s Study')
  })

  it('offers to unlock or subscribe once they are used up', () => {
    expect(ctaTitle(aCta({ kind: 'free_exhausted', isRewardedUnlockOffered: true }), true, strings)).toBe('Unlock')
    expect(ctaTitle(aCta({ kind: 'free_exhausted' }), true, strings)).toBe('Subscribe to Pro')
  })

  it('offers Pro the study itself', () => {
    expect(ctaTitle(aCta(), true, strings)).toBe('View Today’s Study')
    expect(ctaTitle(aCta(), false, strings)).toBe('View That Day’s Study')
  })
})

describe('quotaHint', () => {
  it('tells the free analyses left or used up, and nothing to Pro', () => {
    expect(quotaHint(aCta({ kind: 'free_with_quota', remaining: 2, limit: 3 }), strings)).toBe(
      '2 of 3 free analyses left · generating uses 1',
    )
    expect(quotaHint(aCta({ kind: 'free_exhausted', limit: 1 }), strings)).toBe('Your 1 free analysis is used up')
    expect(quotaHint(aCta(), strings)).toBeNull()
  })
})

describe('messageText', () => {
  it('translates the known messages and skips an unknown one', () => {
    expect(messageText('offline', strings)).toBe(strings.messages.offline)
    expect(messageText('never_show_confirmation', strings)).toBe(strings.messages.never_show_confirmation)
    expect(messageText('later', strings)).toBeNull()
  })
})
