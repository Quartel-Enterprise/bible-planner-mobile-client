import { relativeDateText } from '@/features/release-notes/format'
import type { AccountMessageKey, AccountMessages, Locale, Messages } from '@/i18n/messages'
import { formatLocalDateTime, formatPlanDate, labelOf } from '@/lib/format'
import type { AccountInfo, Device, RelativeTime } from './model'

/** When a device was last active, as the other UIs word it ("Active now", "3 min ago", "Yesterday"). */
export function relativeTimeText(time: RelativeTime, messages: Messages, locale: Locale): string | null {
  const words = messages.account.relativeTime
  const count = time.count ?? 0
  switch (time.kind) {
    case 'just_now':
      return words.justNow
    case 'minutes_ago':
      return words.minutesAgo(count)
    case 'hours_ago':
      return words.hoursAgo(count)
    case 'older':
      return time.date ? relativeDateText(time.date, messages.releaseNotes, locale) : null
    default:
      return null
  }
}

/** A device's second line: where it is, if known, and when it was last active. */
export function deviceDetailLine(device: Device, messages: Messages, locale: Locale): string {
  const relative = relativeTimeText(device.lastActive, messages, locale) ?? ''
  return device.locationLine ? `${device.locationLine} · ${relative}` : relative
}

/** The last login as the other UIs word it, always on a 24-hour clock ("Today, 14:05"), or the unknown mark. */
export function lastLoginText(info: AccountInfo, messages: Messages, locale: Locale): string {
  const day = info.lastSignInDay ? relativeDateText(info.lastSignInDay, messages.releaseNotes, locale) : null
  const time = formatLocalDateTime(info.lastSignInDateTime, locale, {
    hour: '2-digit',
    minute: '2-digit',
    hourCycle: 'h23',
  })
  return day && time ? `${day}, ${time}` : messages.account.details.unknown
}

export function createdAtText(info: AccountInfo, strings: AccountMessages, locale: Locale): string {
  return formatPlanDate(info.createdDate, locale, { dateStyle: 'medium' }) ?? strings.details.unknown
}

/** A snackbar key AccountDetailsPresenter gives, translated; null for one this app doesn't know yet. */
export function accountDetailsMessageText(key: string, strings: AccountMessages): string | null {
  return Object.hasOwn(strings.details.messages, key) ? strings.details.messages[key as AccountMessageKey] : null
}

export function loginMethodText(method: string, strings: AccountMessages): string {
  return labelOf(strings.details.loginMethods, method)
}
