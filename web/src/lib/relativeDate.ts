import type { Locale, ReleaseNotesMessages } from '@/i18n/messages'
import { formatPlanDate } from '@/lib/format'

/** The shared DateRepresentation, as the presenters give it (JsRelativeDate). */
export interface RelativeDate {
  /** "today", "yesterday", "tomorrow", "days_ago", "last_week", "weeks_ago", "last_month", "months_ago" or "date". */
  readonly kind: string
  /** How many days, weeks or months ago. */
  readonly count: number | null | undefined
  /** An ISO date, for the "date" kind. */
  readonly date: string | null | undefined
}

/** The words of a relative date, android/designsystem's, kept with the release notes' strings. */
export type RelativeDateMessages = ReleaseNotesMessages['relativeDate']

/** A date as the other UIs word it ("Today", "3 weeks ago", "Jan 31, 2026"), null for one it can't read. */
export function formatRelativeDate(date: RelativeDate, words: RelativeDateMessages, locale: Locale): string | null {
  const count = date.count ?? 0
  switch (date.kind) {
    case 'today':
      return words.today
    case 'yesterday':
      return words.yesterday
    case 'tomorrow':
      return words.tomorrow
    case 'days_ago':
      return words.daysAgo(count)
    case 'last_week':
      return words.lastWeek
    case 'weeks_ago':
      return words.weeksAgo(count)
    case 'last_month':
      return words.lastMonth
    case 'months_ago':
      return words.monthsAgo(count)
    case 'date':
      return formatPlanDate(date.date, locale, { dateStyle: 'medium' })
    default:
      return null
  }
}
