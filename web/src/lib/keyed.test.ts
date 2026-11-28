import { describe, expect, it } from 'vitest'

import { hasKey, keyedLookup } from './keyed'

const record = { monthly: 'Monthly', annual: 'Annual' }

describe('keyedLookup', () => {
  it('reads the entry of a known key', () => {
    expect(keyedLookup(record, 'annual', 'fallback')).toBe('Annual')
  })

  it('falls back for an unknown, missing or inherited key', () => {
    expect(keyedLookup(record, 'weekly', 'fallback')).toBe('fallback')
    expect(keyedLookup(record, null, 'fallback')).toBe('fallback')
    expect(keyedLookup(record, undefined, null)).toBeNull()
    expect(hasKey(record, 'toString')).toBe(false)
  })
})
