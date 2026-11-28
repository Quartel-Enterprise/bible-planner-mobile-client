import { describe, expect, it } from 'vitest'

import { formatLocalDateTime, parseLocalDateTime } from './format'

describe('local date and time', () => {
  it('reads the wall clock time without a time zone moving it', () => {
    expect(parseLocalDateTime('2026-01-31T07:05')?.toISOString()).toBe('2026-01-31T07:05:00.000Z')
    expect(parseLocalDateTime('2026-01-31')).toBeNull()
  })

  it('formats in the locale', () => {
    expect(formatLocalDateTime('2026-01-31T19:05', 'pt-BR', { dateStyle: 'short', timeStyle: 'short' })).toBe(
      '31/01/2026, 19:05',
    )
    expect(formatLocalDateTime(undefined, 'en', { dateStyle: 'short' })).toBeNull()
  })
})
