import { formatPlanDate } from '@/lib/format'
import {
  isLocale,
  type ColorSchemeKey,
  type Locale,
  type Messages,
  type ProfileMessageKey,
  type ProfileMessages,
  type ThemeKey,
} from '@/i18n/messages'
import type { AnnotationsSummary, ProfileAccount, ProfileState } from './model'

const separator = ' · '

function hasKey<K extends string>(record: Record<K, string>, key: string | null | undefined): key is K {
  return key != null && Object.hasOwn(record, key)
}

/** The theme, with the color scheme it draws with, as the shared state reports them; null while the theme loads. */
export function themeSubtitle(state: ProfileState, strings: ProfileMessages): string | null {
  if (!hasKey<ThemeKey>(strings.themes, state.theme)) return null
  const theme = strings.themes[state.theme]
  if (!hasKey<ColorSchemeKey>(strings.colorSchemes, state.colorScheme)) return theme
  return `${theme} • ${strings.colorSchemes[state.colorScheme]}`
}

/** The app language, named in the page's language; null while it loads. */
export function languageSubtitle(state: ProfileState, messages: Messages): string | null {
  return isLocale(state.language) ? messages.languageNames[state.language] : null
}

/** The version's name, with how much of it has downloaded while a download runs. */
export function bibleVersionSubtitle(state: ProfileState, locale: Locale): string | null {
  const name = state.bibleVersionName
  if (!name) return null
  const progress = state.bibleDownloadProgress
  if (progress == null) return name
  // Why: truncated like the other UIs, so an unfinished download never reads 100%; the epsilon keeps 0.29 at 29.
  const wholePercent = Math.floor(progress * 100 + 1e-9) / 100
  const percent = new Intl.NumberFormat(locale, { style: 'percent', maximumFractionDigits: 0 }).format(wholePercent)
  return `${name} (${percent})`
}

/** The plan's start date, said as today when it is. */
export function planStartDateSubtitle(state: ProfileState, locale: Locale, strings: ProfileMessages): string | null {
  const date = formatPlanDate(state.planStartDate, locale, { dateStyle: 'medium' })
  if (!date) return null
  return state.planStartDate === state.currentDate ? strings.todayDate(date) : date
}

export function studySuggestionSubtitle(state: ProfileState, strings: ProfileMessages): string | null {
  return hasKey(strings.studySuggestion, state.studySuggestion) ? strings.studySuggestion[state.studySuggestion] : null
}

/** The counts of the selected version's annotations, or what the screen holds when there are none. */
export function annotationsSummaryText(summary: AnnotationsSummary, strings: ProfileMessages): string {
  if (summary.highlightCount + summary.savedCount + summary.noteCount === 0) return strings.annotationsSummaryEmpty
  return [
    strings.highlightCount(summary.highlightCount),
    strings.savedCount(summary.savedCount),
    strings.noteCount(summary.noteCount),
  ].join(separator)
}

/** The annotations kept in the other versions, null when there are none. */
export function otherVersionsText(summary: AnnotationsSummary, strings: ProfileMessages): string | null {
  if (summary.otherVersions.length === 0) return null
  return summary.otherVersions
    .map((version) => strings.otherVersionCount(version.count, version.versionAbbreviation))
    .join(separator)
}

export function accountTitle(account: ProfileAccount, strings: ProfileMessages): string {
  if (account.status === 'logged_in') return account.displayName?.trim() || strings.noName
  if (account.status === 'error') return strings.accountErrorTitle
  return strings.loggedOutTitle
}

export function accountSubtitle(account: ProfileAccount, strings: ProfileMessages): string {
  if (account.status === 'logged_in') return account.email ?? ''
  if (account.status === 'error') return strings.accountErrorSubtitle
  return strings.loggedOutSubtitle
}

/** Up to two initials of the name, empty without one (the avatar shows a person instead). */
export function initials(name: string | null | undefined): string {
  return (name ?? '')
    .trim()
    .split(/\s+/)
    .filter((word) => word.length > 0)
    .slice(0, 2)
    // Why: by code point, so a name that starts with an emoji doesn't show half of a surrogate pair.
    .map((word) => (Array.from(word)[0] ?? '').toUpperCase())
    .join('')
}

/** A snackbar's text by the key ProfilePresenter gives; null for a key the web doesn't know. */
export function profileMessageText(key: string, strings: ProfileMessages): string | null {
  return hasKey<ProfileMessageKey>(strings.messages, key) ? strings.messages[key] : null
}
