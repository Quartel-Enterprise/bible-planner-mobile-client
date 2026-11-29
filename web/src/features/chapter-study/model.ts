import type { StudyHero } from '@/features/study/model'

export type { BookNames } from '@/lib/format'

/*
 * The shapes of the shared library's chapter study types that the screen reads (JsChapterStudyState and the rest of
 * ChapterStudyPresenter.kt), so the components take plain objects in tests and the real classes in the app.
 */

export interface ChapterStudyOutlineSection {
  /** The section's verses as the other UIs write them ("1-5"). */
  readonly verses: string
  readonly title: string
}

export interface ChapterStudyKeyVerse {
  readonly verses: string
  /** May be blank. */
  readonly note: string
  /** The verse in the selected Bible version, null when it couldn't be read. */
  readonly text: string | null | undefined
}

export interface ChapterStudyCrossReference {
  readonly bookId: string
  readonly chapterNumber: number
  readonly verses: string
}

export interface ChapterStudy {
  readonly summary: string
  readonly context: string
  readonly outline: readonly ChapterStudyOutlineSection[]
  readonly peopleAndPlaces: readonly string[]
  readonly keyVerse: ChapterStudyKeyVerse | null | undefined
  readonly crossReferences: readonly ChapterStudyCrossReference[]
  readonly reflectionQuestions: readonly string[]
}

export interface ChapterStudyState {
  readonly bookId: string
  readonly chapterNumber: number
  /** "loading", "not_generated", "generating", "failed" or "loaded". */
  readonly content: string
  readonly hero: StudyHero | null | undefined
  readonly currentPhaseIndex: number
  readonly isOffline: boolean
  readonly study: ChapterStudy | null | undefined
}

/** The events the screen sends: ChapterStudyPresenter's handle methods, or a test's fake. */
export interface ChapterStudyEvents {
  handleGenerateClick(): void
  handleRetryClick(): void
  handleOutlineSectionClick(index: number): void
  handleShareKeyVerseClick(): void
  handleCrossReferenceClick(index: number): void
  handleAskAiClick(): void
}
