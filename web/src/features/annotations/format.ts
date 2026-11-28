import type { AnnotationsMessages, HighlightPresetKey, Locale } from '@/i18n/messages'
import { bookName, formatPlanDate, labelOf, parsePlanDate } from '@/lib/format'
import type { AnnotationGroup, AnnotationItem, AnnotationsContent, BookNames, HighlightColor } from './model'

/** A passage's reference as the other UIs write it ("John 3:16-17"). */
export function passageTitle(item: AnnotationItem, bookNames: BookNames): string {
  const reference = `${bookName(item.bookId, bookNames)} ${String(item.chapterNumber)}`
  return item.verseNumbers ? `${reference}:${item.verseNumbers}` : reference
}

function capitalize(text: string, locale: Locale): string {
  return text.charAt(0).toLocaleUpperCase(locale) + text.slice(1)
}

/** A group's title: today, yesterday, or its month ("September", or "September 2025" for another year). */
export function groupTitle(group: AnnotationGroup, strings: AnnotationsMessages, locale: Locale): string {
  if (group.label === 'today') return strings.today
  if (group.label === 'yesterday') return strings.yesterday
  if (group.month == null) return group.label
  // Why: a month with no year still needs a full date to format, and the first day exists in every month.
  const isoMonth = String(group.month).padStart(2, '0')
  const date = `${String(group.year ?? 2000)}-${isoMonth}-01`
  const text = formatPlanDate(date, locale, { month: 'long' })
  if (!text) return group.label
  // Why: the year follows the month name as on the other UIs ("Dezembro 2025"), not Intl's "dezembro de 2025".
  const monthName = capitalize(text, locale)
  return group.year == null ? monthName : `${monthName} ${String(group.year)}`
}

function shortDate(isoDate: string, today: string, locale: Locale): string {
  const isOtherYear = isoDate.slice(0, 4) !== today.slice(0, 4)
  const options: Intl.DateTimeFormatOptions = isOtherYear
    ? { day: 'numeric', month: 'short', year: 'numeric' }
    : { day: 'numeric', month: 'short' }
  return formatPlanDate(isoDate, locale, options) ?? isoDate
}

/** The applied custom range ("Sep 20 – Sep 26", or one date for a single day), null before one is applied. */
export function customRangeText(content: AnnotationsContent, locale: Locale): string | null {
  const { customRangeStart: start, customRangeEnd: end, today } = content
  if (!start || !end) return null
  const startText = shortDate(start, today, locale)
  return start === end ? startText : `${startText} – ${shortDate(end, today, locale)}`
}

/**
 * A period's text: the applied range for the custom period, and "Date" on the filter button while every date shows,
 * as on the other UIs.
 */
export function periodLabel(
  period: string,
  content: AnnotationsContent,
  strings: AnnotationsMessages,
  locale: Locale,
  isButton: boolean,
): string {
  if (period === 'custom') {
    const range = customRangeText(content, locale)
    if (range) return range
  }
  if (period === 'any' && isButton) return strings.filterDate
  return labelOf(strings.periods, period)
}

const presetSwatches: Record<HighlightPresetKey, string> = {
  teal: '#26C6DA',
  green: '#66BB6A',
  yellow: '#E0CC30',
  pink: '#EC6FA8',
  orange: '#FF9E5E',
  purple: '#B388F5',
}

const presetBackgroundAlphas: Record<HighlightPresetKey, number> = {
  teal: 0.3,
  green: 0.3,
  yellow: 0.35,
  pink: 0.3,
  orange: 0.32,
  purple: 0.32,
}

const CUSTOM_SATURATION = 80
const CUSTOM_BACKGROUND_ALPHA = 0.35

function presetOf(color: HighlightColor): HighlightPresetKey | null {
  return color.preset != null && color.preset in presetSwatches ? (color.preset as HighlightPresetKey) : null
}

function withAlpha(hex: string, alpha: number): string {
  const red = parseInt(hex.slice(1, 3), 16)
  const green = parseInt(hex.slice(3, 5), 16)
  const blue = parseInt(hex.slice(5, 7), 16)
  return `rgb(${String(red)} ${String(green)} ${String(blue)} / ${String(alpha)})`
}

/*
 * Why: the same colors the shared UI's HighlightColorExtensions draw, so a highlight looks alike on every platform: a
 * preset's swatch, or a custom color's hue and lightness at 80% saturation. An unknown preset shows as grey.
 */
export function swatchColor(color: HighlightColor): string {
  const preset = presetOf(color)
  if (preset) return presetSwatches[preset]
  if (color.hue != null && color.lightness != null) {
    return `hsl(${String(color.hue)} ${String(CUSTOM_SATURATION)}% ${String(color.lightness)}%)`
  }
  return 'rgb(128 128 128)'
}

/** The translucent color a highlighted passage's tile is filled with. */
export function highlightBackground(color: HighlightColor): string {
  const preset = presetOf(color)
  if (preset) return withAlpha(presetSwatches[preset], presetBackgroundAlphas[preset])
  if (color.hue != null && color.lightness != null) {
    return `hsl(${String(color.hue)} ${String(CUSTOM_SATURATION)}% ${String(color.lightness)}% / ${String(CUSTOM_BACKGROUND_ALPHA)})`
  }
  return 'rgb(128 128 128 / 0.3)'
}

/** A color's name for screen readers ("Teal", or "custom color"). */
export function colorName(color: HighlightColor, strings: AnnotationsMessages): string {
  return strings.colors[presetOf(color) ?? 'custom']
}

/** Whether an ISO date is one the range picker accepts: a real date no later than today (ISO dates compare as text). */
export function isSelectableDate(date: string, today: string): boolean {
  // Why: Date.UTC rolls a day past the month's end over ("2026-02-30" is March 2), which LocalDate.parse refuses.
  const parsed = parsePlanDate(date)
  return parsed !== null && parsed.toISOString().slice(0, 10) === date && date <= today
}
