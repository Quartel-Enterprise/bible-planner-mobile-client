import type { Locale } from '@/i18n/messages'

/** Book names by BookId name ("GEN"), from the shared resources. */
export type BookNames = ReadonlyMap<string, string>

/*
 * Why: book names come from the shared resources asynchronously and could fail to load; the BookId name keeps the
 * passage readable meanwhile instead of showing only its chapters.
 */
export function bookName(bookId: string, bookNames: BookNames): string {
  return bookNames.get(bookId) ?? bookId
}

/** A passage's reference as the other UIs write it ("John 3:16-17"), or its chapter's ("John 3") without verses. */
export function verseReference(
  bookId: string,
  chapterNumber: number,
  verses: string | null | undefined,
  bookNames: BookNames,
): string {
  const reference = `${bookName(bookId, bookNames)} ${String(chapterNumber)}`
  return verses ? `${reference}:${verses}` : reference
}

/** The text of a key a presenter gives, or the key itself for one this app doesn't know yet. */
export function labelOf<K extends string>(labels: Record<K, string>, key: string): string {
  return key in labels ? labels[key as K] : key
}

/** A planned date, an ISO date without a time zone, read as that calendar day wherever the browser is. */
export function parsePlanDate(isoDate: string): Date | null {
  const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(isoDate)
  if (!match) return null
  const [, year, month, day] = match
  return new Date(Date.UTC(Number(year), Number(month) - 1, Number(day)))
}

/**
 * A local date and time without a time zone ("2026-01-31T07:05"), read as that wall clock time wherever the browser
 * is: like a planned date, it is kept in UTC so formatting never moves it.
 */
export function parseLocalDateTime(isoDateTime: string): Date | null {
  const match = /^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2})/.exec(isoDateTime)
  if (!match) return null
  const [, year, month, day, hour, minute] = match
  return new Date(Date.UTC(Number(year), Number(month) - 1, Number(day), Number(hour), Number(minute)))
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

/** Formats a local date and time (see parseLocalDateTime) in the UI's locale. */
export function formatLocalDateTime(
  isoDateTime: string | null | undefined,
  locale: Locale,
  options: Intl.DateTimeFormatOptions,
): string | null {
  const date = isoDateTime ? parseLocalDateTime(isoDateTime) : null
  if (!date) return null
  return getDateFormat(locale, options).format(date)
}
