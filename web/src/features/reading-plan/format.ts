import type { Locale, MotivationKey, ReadingPlanMessages } from '@/i18n/messages'
import type { BookNames, Passage, PlanMotivation } from './model'

/*
 * Why: book names come from the shared resources asynchronously and could fail to load; the BookId name keeps the
 * passage readable meanwhile instead of showing only its chapters.
 */
export function bookName(bookId: string, bookNames: BookNames): string {
  return bookNames.get(bookId) ?? bookId
}

/** The passages of a day, such as "Genesis 1-3, Psalms 1", as every UI writes them. */
export function readingLabel(passages: readonly Passage[], bookNames: BookNames): string {
  return passages
    .map((passage) => {
      const name = bookName(passage.bookId, bookNames)
      return passage.chapterRanges ? `${name} ${passage.chapterRanges}` : name
    })
    .join(', ')
}

/** A planned date, an ISO date without a time zone, read as that calendar day wherever the browser is. */
export function parsePlanDate(isoDate: string): Date | null {
  const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(isoDate)
  if (!match) return null
  const [, year, month, day] = match
  return new Date(Date.UTC(Number(year), Number(month) - 1, Number(day)))
}

const dateFormats = new Map<string, Intl.DateTimeFormat>()

// Why: every day row formats its date several times on each render, and building an Intl formatter is costly.
function getDateFormat(locale: Locale, options: Intl.DateTimeFormatOptions): Intl.DateTimeFormat {
  const key = `${locale}|${JSON.stringify(options)}`
  let format = dateFormats.get(key)
  if (!format) {
    format = new Intl.DateTimeFormat(locale, { ...options, timeZone: 'UTC' })
    dateFormats.set(key, format)
  }
  return format
}

/** Formats a planned date in the UI's locale; the date is kept in UTC so no time zone moves it a day. */
export function formatPlanDate(
  isoDate: string | null | undefined,
  locale: Locale,
  options: Intl.DateTimeFormatOptions,
): string | null {
  const date = isoDate ? parsePlanDate(isoDate) : null
  if (!date) return null
  return getDateFormat(locale, options).format(date)
}

/** A short date, like "Jan 5", for the hero. */
export function shortPlanDate(isoDate: string | null | undefined, locale: Locale): string | null {
  return formatPlanDate(isoDate, locale, { month: 'short', day: 'numeric' })
}

/** The Bible's read share, given from 0 to 100, as a percentage in the locale (up to two decimals). */
export function formatProgress(progress: number, locale: Locale): string {
  return new Intl.NumberFormat(locale, { style: 'percent', maximumFractionDigits: 2 }).format(progress / 100)
}

function isMotivationKey(key: string, strings: ReadingPlanMessages): key is MotivationKey {
  return Object.hasOwn(strings.motivation, key)
}

/** The motivation line; an unknown key (one Kotlin adds later) falls back to the plan's first message. */
export function motivationText(motivation: PlanMotivation, strings: ReadingPlanMessages, bookNames: BookNames): string {
  const book = motivation.bookId ? bookName(motivation.bookId, bookNames) : ''
  switch (motivation.key) {
    case 'milestone_only_one_left':
      return strings.motivationOnlyOneBookLeft(book)
    case 'milestone_book_completed':
      return strings.motivationBookCompleted(book)
    default:
      return isMotivationKey(motivation.key, strings) ? strings.motivation[motivation.key] : strings.motivation.overall_zero
  }
}

/** The element id a week scrolls to when the ViewModel asks for it. */
export function weekElementId(weekNumber: number): string {
  return `reading-plan-week-${String(weekNumber)}`
}
