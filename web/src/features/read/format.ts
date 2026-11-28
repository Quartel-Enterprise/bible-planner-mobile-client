import type { Locale, ReadMessages } from '@/i18n/messages'
import { bookName } from '@/lib/format'
import type { BookNames, ReadChapterLink, ReadMissingChapter } from './model'

/** A chapter's name, such as "Genesis 3". */
export function chapterTitle(chapter: ReadChapterLink, bookNames: BookNames, strings: ReadMessages): string {
  return strings.chapterTitle(bookName(chapter.bookId, bookNames), chapter.chapterNumber)
}

/** The key that tells chapters apart, also when vertical reading shows several. */
export function chapterKey(chapter: ReadChapterLink): string {
  return `${chapter.bookId}-${String(chapter.chapterNumber)}`
}

/** The element id of a verse, which a verse focus scrolls to. */
export function verseElementId(chapter: ReadChapterLink, verseNumber: number): string {
  return `verse-${chapterKey(chapter)}-${String(verseNumber)}`
}

// Why: the swatches and background opacities of :ui:component's HighlightColorExtensions, so highlights match the apps.
const presetHighlights: Record<string, { rgb: string; alpha: number }> = {
  teal: { rgb: '38 198 218', alpha: 0.3 },
  green: { rgb: '102 187 106', alpha: 0.3 },
  yellow: { rgb: '224 204 48', alpha: 0.35 },
  pink: { rgb: '236 111 168', alpha: 0.3 },
  orange: { rgb: '255 158 94', alpha: 0.32 },
  purple: { rgb: '179 136 245', alpha: 0.32 },
}

function clamp(value: number, min: number, max: number): number {
  return Math.min(Math.max(value, min), max)
}

/** The background of a highlighted verse, from its HighlightColor key; null for an unknown key. */
export function highlightBackground(key: string): string | null {
  const preset = presetHighlights[key]
  if (preset) return `rgb(${preset.rgb} / ${String(preset.alpha)})`
  // Why: as HighlightColor.fromKey, which reads any integer, so values out of range are clamped instead of dropped.
  const match = /^c:([+-]?\d+):([+-]?\d+)$/.exec(key)
  if (!match) return null
  const hue = clamp(Number(match[1]), 0, 360)
  const lightness = clamp(Number(match[2]), 0, 100)
  return `hsl(${String(hue)} 80% ${String(lightness)}% / 0.35)`
}

const bytesInMegabyte = 1024 * 1024

/** A size in megabytes with one decimal, as the apps write a Bible version's size ("12.3 MB"). */
export function megabytesText(bytes: number, locale: Locale): string {
  const megabytes = Math.floor((bytes / bytesInMegabyte) * 10) / 10
  const number = new Intl.NumberFormat(locale, { minimumFractionDigits: 1, maximumFractionDigits: 1 }).format(megabytes)
  return `${number} MB`
}

/** A download's progress, a 0 to 1 share, as a percentage with up to two decimals, as the apps write it. */
export function percentText(progress: number, locale: Locale): string {
  return new Intl.NumberFormat(locale, { style: 'percent', maximumFractionDigits: 2 }).format(progress)
}

/** What the missing chapter's download shows under its bar, null when it isn't in progress. */
export function downloadStatusText(missing: ReadMissingChapter, strings: ReadMessages, locale: Locale): string | null {
  const percent = percentText(missing.progress, locale)
  let status: string
  if (missing.downloadStatus === 'downloading') status = strings.downloadingProgress(percent)
  else if (missing.downloadStatus === 'paused') status = strings.pausedProgress(percent)
  else return null
  const size = missing.versionSizeInBytes
  if (size == null) return status
  return strings.statusWithSize(
    status,
    strings.sizeProgress(megabytesText(size * missing.progress, locale), megabytesText(size, locale)),
  )
}

/** The label of the button that starts or resumes the download, null while it downloads. */
export function downloadButtonText(missing: ReadMissingChapter, strings: ReadMessages, locale: Locale): string | null {
  if (missing.downloadStatus === 'downloading') return null
  if (missing.downloadStatus === 'paused') return strings.resumeDownload
  const size = missing.versionSizeInBytes
  return size == null ? strings.downloadVersion : strings.downloadVersionWithSize(megabytesText(size, locale))
}
