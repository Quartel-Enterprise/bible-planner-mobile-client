import type { HighlightPresetKey } from '@/i18n/messages'

// Why: the swatches and background opacities of :ui:component's HighlightColorExtensions, so highlights match the apps.
const presetHighlights: Record<HighlightPresetKey, { swatch: string; alpha: number }> = {
  teal: { swatch: '#26C6DA', alpha: 0.3 },
  green: { swatch: '#66BB6A', alpha: 0.3 },
  yellow: { swatch: '#E0CC30', alpha: 0.35 },
  pink: { swatch: '#EC6FA8', alpha: 0.3 },
  orange: { swatch: '#FF9E5E', alpha: 0.32 },
  purple: { swatch: '#B388F5', alpha: 0.32 },
}

// Why: a custom color keeps its hue and lightness and is drawn at this saturation, as HighlightColorExtensions does.
const CUSTOM_SATURATION = 80
const CUSTOM_BACKGROUND_ALPHA = 0.35

/** Whether a HighlightColor key or preset names one of the presets. */
export function isHighlightPreset(key: string | null | undefined): key is HighlightPresetKey {
  return key != null && Object.hasOwn(presetHighlights, key)
}

/** A preset's solid swatch, as a hex color. */
export function presetSwatch(preset: HighlightPresetKey): string {
  return presetHighlights[preset].swatch
}

/** The translucent background a passage highlighted with a preset is drawn on. */
export function presetBackground(preset: HighlightPresetKey): string {
  const { swatch, alpha } = presetHighlights[preset]
  const red = parseInt(swatch.slice(1, 3), 16)
  const green = parseInt(swatch.slice(3, 5), 16)
  const blue = parseInt(swatch.slice(5, 7), 16)
  return `rgb(${String(red)} ${String(green)} ${String(blue)} / ${String(alpha)})`
}

/** A custom color's solid swatch, from its hue (0-360) and lightness (0-100). */
export function customSwatch(hue: number, lightness: number): string {
  return `hsl(${String(hue)} ${String(CUSTOM_SATURATION)}% ${String(lightness)}%)`
}

/** The translucent background a passage highlighted with a custom color is drawn on. */
export function customBackground(hue: number, lightness: number): string {
  return `hsl(${String(hue)} ${String(CUSTOM_SATURATION)}% ${String(lightness)}% / ${String(CUSTOM_BACKGROUND_ALPHA)})`
}
