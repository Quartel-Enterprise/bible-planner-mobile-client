import { describe, expect, it } from 'vitest'

import { applyDocumentLocale } from './locale'
import { isLocale, locales, messages, resolveLocale } from './messages'

describe('resolveLocale', () => {
  it('picks the first language the app has', () => {
    expect(resolveLocale(['fr-FR', 'es-MX', 'en-US'])).toBe('es')
  })

  it('maps any Portuguese to pt-BR', () => {
    expect(resolveLocale(['pt-PT'])).toBe('pt-BR')
    expect(resolveLocale(['pt'])).toBe('pt-BR')
  })

  it('matches regardless of case', () => {
    expect(resolveLocale(['PT-br'])).toBe('pt-BR')
  })

  it('falls back to English when none matches', () => {
    expect(resolveLocale(['fr-FR', 'de'])).toBe('en')
    expect(resolveLocale([])).toBe('en')
  })
})

/** Every string of a messages tree, with each function called on sample arguments (a count, then a name). */
function allTexts(value: unknown): string[] {
  if (typeof value === 'string') return [value]
  if (typeof value === 'function') return [String((value as (...args: unknown[]) => unknown)(2, 'Ruth'))]
  if (typeof value === 'object' && value !== null) return Object.values(value).flatMap(allTexts)
  return []
}

describe('messages', () => {
  it('has every string in every locale', () => {
    for (const locale of locales) {
      const texts = allTexts(messages[locale])
      expect(texts.length).toBe(allTexts(messages.en).length)
      for (const text of texts) {
        expect(text.trim()).not.toBe('')
      }
    }
  })

  it('picks the plural form by count', () => {
    const { streakDays } = messages.en.readingPlan

    expect(streakDays(1)).toBe('1 day in a row')
    expect(streakDays(3)).toBe('3 days in a row')
    expect(messages['pt-BR'].readingPlan.seeMoreWeeks(1)).toBe('Ver mais 1 semana')
    expect(messages.es.readingPlan.seeMoreWeeks(4)).toBe('Ver 4 semanas más')
  })
})

describe('isLocale', () => {
  it('accepts only the exact tags the app has', () => {
    expect(isLocale('pt-BR')).toBe(true)
    expect(isLocale('pt')).toBe(false)
    expect(isLocale(null)).toBe(false)
  })
})

describe('applyDocumentLocale', () => {
  it('sets the document language and the title in it', () => {
    applyDocumentLocale('pt-BR')

    expect(document.documentElement.lang).toBe('pt-BR')
    expect(document.title).toBe(messages['pt-BR'].appName)
  })
})
