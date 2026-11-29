import { describe, expect, it } from 'vitest'

import { messages } from '@/i18n/messages'
import { CARD_HEIGHT, cardContent, cardPalette, fitQuote, layoutCard, wrapText, type CardContent } from './shareCard'
import { aState, parchment, violet } from './testData'

/** Every character as wide as half the font's size, read from the CSS font ("italic 16px ..."). */
function fakeMeasure(text: string, font: string): number {
  const size = Number(/(\d+(?:\.\d+)?)px/.exec(font)?.[1] ?? 10)
  return text.length * size * 0.5
}

function aContent(overrides: Partial<CardContent> = {}): CardContent {
  return { ...cardContent(aState(), messages.en.shareVerse), ...overrides }
}

describe('cardPalette', () => {
  it('takes a preset background colors', () => {
    expect(cardPalette(aState({ background: 'PARCHMENT' }))).toEqual({
      start: parchment.startColor,
      end: parchment.endColor,
      text: parchment.textColor,
      subtitle: parchment.subtitleColor,
    })
  })

  it('falls back to the first preset for an unknown one', () => {
    expect(cardPalette(aState({ background: 'NEON' })).start).toBe(violet.startColor)
  })

  it('darkens a dark custom color toward its end, under white text', () => {
    expect(cardPalette(aState({ background: 'custom', customHue: 350, customLightness: 42 }))).toEqual({
      start: 'hsla(350, 50%, 42%, 1)',
      end: 'hsla(2, 50%, 24%, 1)',
      text: '#FFFFFF',
      subtitle: 'rgba(255, 255, 255, 0.72)',
    })
  })

  it('lightens a light custom color toward its end, under dark text, within its bounds', () => {
    expect(cardPalette(aState({ background: 'custom', customHue: 100, customLightness: 85 }))).toEqual({
      start: 'hsla(100, 50%, 85%, 1)',
      end: 'hsla(112, 50%, 90%, 1)',
      text: 'hsla(100, 35%, 16%, 1)',
      subtitle: 'hsla(100, 35%, 16%, 0.65)',
    })
    expect(cardPalette(aState({ background: 'custom', customLightness: 20 })).end).toBe('hsla(277, 50%, 8%, 1)')
  })

  it('draws white text over the photo scrim', () => {
    expect(cardPalette(aState({ background: 'photo' })).text).toBe('#FFFFFF')
  })
})

describe('cardContent', () => {
  it('shows the streak only when it is on and there is one, and the mark while it is shown', () => {
    const strings = messages.en.shareVerse

    expect(cardContent(aState({ isStreakShown: true, streakDays: 1 }), strings).streakText).toBe('1 day in a row')
    expect(cardContent(aState({ isStreakShown: true, streakDays: 0 }), strings).streakText).toBeNull()
    expect(cardContent(aState({ isWatermarkShown: false }), strings).watermarkText).toBeNull()
  })
})

describe('wrapText', () => {
  const measure = (text: string) => text.length

  it('breaks at spaces and keeps the line breaks', () => {
    expect(wrapText('In the beginning God\ncreated', 10, measure)).toEqual(['In the', 'beginning', 'God', 'created'])
  })

  it('splits a word longer than the line', () => {
    expect(wrapText('abcdefghij', 4, measure)).toEqual(['abcd', 'efgh', 'ij'])
  })

  it('splits a run of emoji between characters, never inside one', () => {
    // Why: each emoji is two UTF-16 code units but measured as one character, so a cut by code unit would halve one.
    const measureCodePoints = (text: string) => Array.from(text).length

    const lines = wrapText('😀😁😂😃😄', 2, measureCodePoints)

    expect(lines).toEqual(['😀😁', '😂😃', '😄'])
  })
})

describe('fitQuote', () => {
  const measure = (text: string, size: number) => text.length * size * 0.5

  it('keeps the largest size when the quote fits', () => {
    expect(fitQuote('Jesus wept.', 190, 100, measure)).toEqual({ size: 16, lines: ['Jesus wept.'] })
  })

  it('shrinks a long quote until it fits', () => {
    const fitted = fitQuote('word '.repeat(60), 190, 200, measure)

    expect(fitted.size).toBeLessThan(16)
    expect(fitted.size).toBeGreaterThanOrEqual(7)
    expect(fitted.lines.length * fitted.size * 1.62).toBeLessThanOrEqual(200)
  })

  it('cuts what still overflows at the smallest size, ending in an ellipsis', () => {
    const fitted = fitQuote('word '.repeat(400), 190, 60, measure)

    expect(fitted.size).toBe(7)
    expect(fitted.lines).toHaveLength(5)
    expect(fitted.lines.at(-1)?.endsWith('…')).toBe(true)
  })
})

describe('layoutCard', () => {
  it('puts the streak above the mark at the bottom, with the reference just above them', () => {
    const layout = layoutCard(aContent({ streakText: '3 days in a row', watermarkText: 'Bible Planner' }), fakeMeasure)

    expect(layout.watermarkTop).toBeCloseTo(CARD_HEIGHT - 26 - 22)
    expect(layout.streakTop).toBeCloseTo(CARD_HEIGHT - 26 - 22 - 10 - 16)
    expect(layout.referenceTop).toBeCloseTo(CARD_HEIGHT - 26 - 22 - 10 - 16 - 16 - 16)
    expect(layout.referenceLines).toEqual(['JOHN 3:16 · KJV'])
  })

  it('gives the quote the footer room when the footer is off', () => {
    const withFooter = layoutCard(aContent(), fakeMeasure)
    const without = layoutCard(aContent({ watermarkText: null }), fakeMeasure)

    expect(without.streakTop).toBeNull()
    expect(without.watermarkTop).toBeNull()
    expect(without.referenceTop).toBeCloseTo(CARD_HEIGHT - 26 - 16)
    expect(without.referenceTop).toBeGreaterThan(withFooter.referenceTop)
  })
})
