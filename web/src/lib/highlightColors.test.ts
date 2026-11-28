import { describe, expect, it } from 'vitest'

import { customBackground, customSwatch, isHighlightPreset, presetBackground, presetSwatch } from './highlightColors'

describe('highlightColors', () => {
  it('recognizes the presets only', () => {
    expect(isHighlightPreset('teal')).toBe(true)
    expect(isHighlightPreset('blue')).toBe(false)
    expect(isHighlightPreset('toString')).toBe(false)
    expect(isHighlightPreset(null)).toBe(false)
  })

  it('draws a preset with its swatch and its background opacity', () => {
    expect(presetSwatch('yellow')).toBe('#E0CC30')
    expect(presetBackground('yellow')).toBe('rgb(224 204 48 / 0.35)')
    expect(presetBackground('teal')).toBe('rgb(38 198 218 / 0.3)')
  })

  it('draws a custom color at 80% saturation, its background translucent', () => {
    expect(customSwatch(200, 50)).toBe('hsl(200 80% 50%)')
    expect(customBackground(200, 50)).toBe('hsl(200 80% 50% / 0.35)')
  })
})
