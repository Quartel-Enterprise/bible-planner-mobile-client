import type { BibleVersionMessages, Locale } from '@/i18n/messages'
import type { BibleVersion } from './model'

const BYTES_IN_MEGABYTE = 1_000_000

/** A size in megabytes with one decimal place, truncated as the apps write it ("12.3 MB"). */
export function megabytesText(bytes: number, strings: BibleVersionMessages): string {
  const whole = Math.floor(bytes / BYTES_IN_MEGABYTE)
  const tenth = Math.floor(((bytes % BYTES_IN_MEGABYTE) * 10) / BYTES_IN_MEGABYTE)
  return strings.megabytes(whole, tenth)
}

/** A download's share as a percentage number with up to two decimals, in the UI's locale ("42.5"). */
function percentText(progress: number, locale: Locale): string {
  return new Intl.NumberFormat(locale, { maximumFractionDigits: 2 }).format(progress * 100)
}

function withSize(status: string, version: BibleVersion, strings: BibleVersionMessages): string {
  if (version.sizeInBytes == null) return status
  return strings.statusWithSize(status, megabytesText(version.sizeInBytes, strings))
}

function withDownloadedSize(status: string, version: BibleVersion, strings: BibleVersionMessages): string {
  if (version.sizeInBytes == null) return status
  const done = megabytesText(version.sizeInBytes * version.progress, strings)
  const total = megabytesText(version.sizeInBytes, strings)
  return strings.statusWithSize(status, strings.sizeProgress(done, total))
}

/** The line under a version's name: its download state, with its size when the server gave one. */
export function statusText(version: BibleVersion, strings: BibleVersionMessages, locale: Locale): string {
  switch (version.downloadStatus) {
    case 'downloaded':
      return withSize(version.hasPendingUpdate ? strings.updateAvailable : strings.downloaded, version, strings)
    case 'downloading':
      return withDownloadedSize(strings.downloadingProgress(percentText(version.progress, locale)), version, strings)
    case 'paused':
      return withDownloadedSize(strings.pausedProgress(percentText(version.progress, locale)), version, strings)
    default:
      return version.sizeInBytes == null ? strings.tapToDownload : megabytesText(version.sizeInBytes, strings)
  }
}

/** The Locale of each Language name BibleVersionPresenter gives, so a group's title is the app language sheet's name. */
const languageLocales: Readonly<Record<string, Locale>> = { ENGLISH: 'en', PORTUGUESE_BRAZIL: 'pt-BR', SPANISH: 'es' }

/** A language group's title; an unknown Language name (one Kotlin adds later) shows as itself. */
export function languageName(language: string, languageNames: Readonly<Record<Locale, string>>): string {
  const locale = Object.hasOwn(languageLocales, language) ? languageLocales[language] : undefined
  return locale === undefined ? language : languageNames[locale]
}

/** The chip's letters, the first three of the version's id, as the apps show them. */
export function abbreviation(versionId: string): string {
  return versionId.slice(0, 3).toUpperCase()
}
