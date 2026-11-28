import type { DayMessages } from '@/i18n/messages'
import { bookName } from '@/lib/format'
import type { BookNames, DayMessage, DayPassageRow } from './model'

/** A row's title, such as "Genesis 3", or the book's name for a whole book. */
export function rowTitle(row: DayPassageRow, bookNames: BookNames): string {
  const name = bookName(row.bookId, bookNames)
  return row.chapterNumber == null ? name : `${name} ${String(row.chapterNumber)}`
}

/** The verses of a partial chapter ("Verses 1–17"), null for a whole chapter or book. */
export function versesText(row: DayPassageRow, strings: DayMessages): string | null {
  if (row.startVerse == null || row.endVerse == null) return null
  return strings.versesRange(row.startVerse, row.endVerse)
}

/** A snackbar's text; an unknown key (one Kotlin adds later) shows its written text, or nothing. */
export function messageText(message: DayMessage, strings: DayMessages): string | null {
  switch (message.key) {
    case 'failed_to_toggle_chapter':
      return strings.failedToToggleChapter
    case 'nothing_to_delete':
      return strings.nothingToDelete
    default:
      return message.text ?? null
  }
}

/** A time of day as the native time input reads it ("07:05"). */
export function timeInputValue(hour: number, minute: number): string {
  return `${String(hour).padStart(2, '0')}:${String(minute).padStart(2, '0')}`
}

/** The hour and minute of a native time input's value, null for an empty or malformed one. */
export function parseTimeInput(value: string): { hour: number; minute: number } | null {
  const match = /^(\d{2}):(\d{2})/.exec(value)
  if (!match) return null
  const hour = Number(match[1])
  const minute = Number(match[2])
  if (hour > 23 || minute > 59) return null
  return { hour, minute }
}
