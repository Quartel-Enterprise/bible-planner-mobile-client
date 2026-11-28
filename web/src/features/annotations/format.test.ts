import { describe, expect, it } from 'vitest'

import { messages } from '@/i18n/messages'
import {
  colorName,
  customRangeText,
  groupTitle,
  highlightBackground,
  isSelectableDate,
  passageTitle,
  periodLabel,
  swatchColor,
} from './format'
import { aContent, aGroup, anItem, bookNames, customColor, yellow } from './testData'

const strings = messages.en.annotations

describe('passageTitle', () => {
  it('writes the book, the chapter and the verses', () => {
    expect(passageTitle(anItem(), bookNames)).toBe('John 3:16-17')
  })

  it('falls back to the book id and leaves out missing verses', () => {
    expect(passageTitle(anItem({ bookId: 'EXO', verseNumbers: '' }), bookNames)).toBe('EXO 3')
  })
})

describe('groupTitle', () => {
  it('names today and yesterday', () => {
    expect(groupTitle(aGroup({ label: 'today' }), strings, 'en')).toBe('Today')
    expect(groupTitle(aGroup({ label: 'yesterday' }), messages.es.annotations, 'es')).toBe('Ayer')
  })

  it('names a month, with its year only for another year, capitalized', () => {
    expect(groupTitle(aGroup({ label: 'month', month: 8, year: null }), strings, 'en')).toBe('August')
    expect(groupTitle(aGroup({ label: 'month', month: 12, year: 2025 }), strings, 'en')).toBe('December 2025')
    expect(groupTitle(aGroup({ label: 'month', month: 3, year: null }), messages['pt-BR'].annotations, 'pt-BR')).toBe(
      'Março',
    )
    expect(groupTitle(aGroup({ label: 'month', month: 12, year: 2025 }), messages['pt-BR'].annotations, 'pt-BR')).toBe(
      'Dezembro 2025',
    )
  })
})

describe('periodLabel', () => {
  it('says Date on the button while every date shows', () => {
    const content = aContent()

    expect(periodLabel('any', content, strings, 'en', true)).toBe('Date')
    expect(periodLabel('any', content, strings, 'en', false)).toBe('Any date')
    expect(periodLabel('last_7_days', content, strings, 'en', true)).toBe('Last 7 days')
  })

  it('shows the applied custom range, with the year only for another year', () => {
    const range = aContent({ customRangeStart: '2026-09-20', customRangeEnd: '2026-09-26' })
    const singleDay = aContent({ customRangeStart: '2025-12-31', customRangeEnd: '2025-12-31' })

    expect(periodLabel('custom', range, strings, 'en', true)).toBe('Sep 20 – Sep 26')
    expect(customRangeText(singleDay, 'en')).toBe('Dec 31, 2025')
    expect(periodLabel('custom', aContent(), strings, 'en', false)).toBe('Custom')
  })

  it('shows an unknown period by its key', () => {
    expect(periodLabel('last_year', aContent(), strings, 'en', false)).toBe('last_year')
  })
})

describe('colors', () => {
  it('draws a preset by its swatch and a translucent tile', () => {
    expect(swatchColor(yellow)).toBe('#E0CC30')
    expect(highlightBackground(yellow)).toBe('rgb(224 204 48 / 0.35)')
    expect(colorName(yellow, strings)).toBe('Yellow')
  })

  it('draws a custom color by its hue and lightness', () => {
    expect(swatchColor(customColor)).toBe('hsl(200 80% 50%)')
    expect(highlightBackground(customColor)).toBe('hsl(200 80% 50% / 0.35)')
    expect(colorName(customColor, strings)).toBe('custom color')
  })

  it('draws an unknown preset grey', () => {
    const unknown = { key: 'blue', preset: 'blue', hue: null, lightness: null }

    expect(swatchColor(unknown)).toBe('rgb(128 128 128)')
    expect(highlightBackground(unknown)).toBe('rgb(128 128 128 / 0.3)')
  })
})

describe('isSelectableDate', () => {
  it('accepts real dates up to today', () => {
    expect(isSelectableDate('2026-09-26', '2026-09-26')).toBe(true)
    expect(isSelectableDate('2026-09-27', '2026-09-26')).toBe(false)
    expect(isSelectableDate('', '2026-09-26')).toBe(false)
  })

  it('refuses a day past the end of its month', () => {
    expect(isSelectableDate('2026-02-30', '2026-09-26')).toBe(false)
    expect(isSelectableDate('2026-02-28', '2026-09-26')).toBe(true)
  })
})
