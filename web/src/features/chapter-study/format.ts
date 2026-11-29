import type { StudyMessages } from '@/i18n/messages'
import { verseReference } from '@/lib/format'
import type { BookNames, ChapterStudyKeyVerse, ChapterStudyState } from './model'

/** The chapter the study is about, such as "Genesis 3". */
export function studiedChapter(state: ChapterStudyState, bookNames: BookNames): string {
  return verseReference(state.bookId, state.chapterNumber, null, bookNames)
}

/** The generation's phases, the first naming the chapter being read. */
export function chapterPhases(chapter: string, strings: StudyMessages): string[] {
  const phases = strings.chapterPhases
  return [phases.reading(chapter), phases.summary, phases.context, phases.questions]
}

/** The key verse's section label, with its short reference ("KEY VERSE · 3:16"). */
export function keyVerseLabel(state: ChapterStudyState, keyVerse: ChapterStudyKeyVerse, strings: StudyMessages): string {
  return strings.sections.keyVerse(`${String(state.chapterNumber)}:${keyVerse.verses}`)
}

/** The line under the key verse: its full reference, with the study's note when it has one. */
export function keyVerseCaption(
  state: ChapterStudyState,
  keyVerse: ChapterStudyKeyVerse,
  bookNames: BookNames,
  strings: StudyMessages,
): string {
  const reference = verseReference(state.bookId, state.chapterNumber, keyVerse.verses, bookNames)
  return keyVerse.note.trim() ? strings.keyVerseCaption(reference, keyVerse.note) : reference
}
