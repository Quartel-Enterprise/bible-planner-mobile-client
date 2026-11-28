import { isLocale, type BibleVersionMessages, type Locale } from '@/i18n/messages'
import type { BibleVersion } from './model'

const BYTES_IN_MEGABYTE = 1_000_000

/** A size in megabytes with one decimal place, truncated as the apps write it ("12.3 MB"). */
export function megabytesText(bytes: number, strings: BibleVersionMessages): string {
  const whole = Math.floor(bytes / BYTES_IN_MEGABYTE)
  const tenth = Math.floor(((bytes % BYTES_IN_MEGABYTE) * 10) / BYTES_IN_MEGABYTE)
  return strings.megabytes(whole, tenth)
}

function withSize(status: string, version: BibleVersion, strings: BibleVersionMessages): string {
  if (version.sizeInBytes == null) return status
  return strings.statusWithSize(status, megabytesText(version.sizeInBytes, strings))
}

function withDownloadedSize(status: string, version: BibleVersion, strings: BibleVersionMessages): string {
  if (version.sizeInBytes == null || version.downloadedBytes == null) return status
  const done = megabytesText(version.downloadedBytes, strings)
  const total = megabytesText(version.sizeInBytes, strings)
  return strings.statusWithSize(status, strings.sizeProgress(done, total))
}

/** The line under a version's name: its download state, with its size when the server gave one. */
export function statusText(version: BibleVersion, strings: BibleVersionMessages): string {
  switch (version.downloadStatus) {
    case 'downloaded':
      return withSize(version.hasPendingUpdate ? strings.updateAvailable : strings.downloaded, version, strings)
    case 'downloading':
      return withDownloadedSize(strings.downloadingProgress(version.progressText), version, strings)
    case 'paused':
      return withDownloadedSize(strings.pausedProgress(version.progressText), version, strings)
    default:
      return version.sizeInBytes == null ? strings.tapToDownload : megabytesText(version.sizeInBytes, strings)
  }
}

/**
 * A language group's title, by the locale tag BibleVersionPresenter gives, as the app language sheet names it; an
 * unknown tag (a language Kotlin adds later) shows as itself.
 */
export function languageName(language: string, languageNames: Readonly<Record<Locale, string>>): string {
  return isLocale(language) ? languageNames[language] : language
}

/** The chip's letters, the first three of the version's id, as the apps show them. */
export function abbreviation(versionId: string): string {
  return versionId.slice(0, 3).toUpperCase()
}
