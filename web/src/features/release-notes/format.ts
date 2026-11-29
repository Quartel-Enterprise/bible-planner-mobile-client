import type { Locale, ReleaseNotesMessages, ReleaseNotesTabKey } from '@/i18n/messages'
import { formatRelativeDate } from '@/lib/relativeDate'
import type { RelativeDate } from './model'

/** A release's date as the other UIs word it ("Today", "3 weeks ago", "Jan 31, 2026"), null for one it can't read. */
export function relativeDateText(date: RelativeDate, strings: ReleaseNotesMessages, locale: Locale): string | null {
  return formatRelativeDate(date, strings.relativeDate, locale)
}

/** A tab's title; an unknown key (one Kotlin adds later) shows as itself. */
export function tabTitle(tab: string, strings: ReleaseNotesMessages): string {
  return Object.hasOwn(strings.tabs, tab) ? strings.tabs[tab as ReleaseNotesTabKey] : tab
}
