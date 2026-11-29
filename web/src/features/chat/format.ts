import type { ChatMessages, Locale } from '@/i18n/messages'
import { formatPlanDate } from '@/lib/format'
import { formatRelativeDate, type RelativeDateMessages } from '@/lib/relativeDate'
import type { ChatConversationGroup, RelativeTime } from './model'

function monthName(month: number, year: number, locale: Locale): string | null {
  const text = formatPlanDate(`${String(year)}-${String(month).padStart(2, '0')}-01`, locale, { month: 'long' })
  return text && text.charAt(0).toLocaleUpperCase(locale) + text.slice(1)
}

/**
 * A history section's title: today, yesterday, the last 7 days, or its month ("September"), which names its year
 * ("September 2025") when it isn't the current one, so two Septembers don't read the same.
 */
export function groupTitle(
  group: ChatConversationGroup,
  strings: ChatMessages,
  locale: Locale,
  currentYear: number,
): string {
  switch (group.bucket) {
    case 'today':
      return strings.today
    case 'yesterday':
      return strings.yesterday
    case 'last_7_days':
      return strings.lastSevenDays
  }
  if (group.month == null || group.year == null) return group.bucket
  const name = monthName(group.month, group.year, locale) ?? String(group.month)
  return group.year === currentYear ? name : strings.monthYear(name, group.year)
}

/** When a conversation was last active, as the other UIs word it ("Active now", "5 min ago", "3 days ago"). */
export function relativeTimeText(
  time: RelativeTime,
  strings: ChatMessages,
  dates: RelativeDateMessages,
  locale: Locale,
): string | null {
  const count = time.count ?? 0
  switch (time.kind) {
    case 'just_now':
      return strings.activeNow
    case 'minutes_ago':
      return strings.minutesAgo(count)
    case 'hours_ago':
      return strings.hoursAgo(count)
    case 'older':
      return time.date ? formatRelativeDate(time.date, dates, locale) : null
    default:
      return null
  }
}

/** Whether the composer can send: the ViewModel ignores a blank question or one sent while an answer streams. */
export function canSend(text: string, isAnswering: boolean): boolean {
  return !isAnswering && text.trim() !== ''
}
