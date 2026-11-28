import type { Locale, ReleaseNotesMessages, ReleaseNotesTabKey } from '@/i18n/messages'
import { formatPlanDate } from '@/lib/format'
import type { RelativeDate } from './model'

/** A release's date as the other UIs word it ("Today", "3 weeks ago", "Jan 31, 2026"), null for one it can't read. */
export function relativeDateText(date: RelativeDate, strings: ReleaseNotesMessages, locale: Locale): string | null {
  const words = strings.relativeDate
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

/** A tab's title; an unknown key (one Kotlin adds later) shows as itself. */
export function tabTitle(tab: string, strings: ReleaseNotesMessages): string {
  return Object.hasOwn(strings.tabs, tab) ? strings.tabs[tab as ReleaseNotesTabKey] : tab
}
