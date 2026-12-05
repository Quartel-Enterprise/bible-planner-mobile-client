/*
 * The shapes of the shared library's reader types that the screen reads (JsReadState and the rest of
 * ReadPresenter.kt), so the components take plain objects in tests and the real classes in the app.
 */

export interface ReadChapterLink {
  readonly bookId: string
  readonly chapterNumber: number
}

export interface ReadVerse {
  readonly number: number
  readonly heading: string | null | undefined
  readonly text: string
  /** A HighlightColor key: a preset ("yellow") or a custom hue and lightness ("c:200:60"). */
  readonly highlight: string | null | undefined
  /** True on the first verse a note covers. */
  readonly hasNoteIcon: boolean
  /** True while the verse is in the selection the verse selection panel acts on. */
  readonly isSelected: boolean
}

export interface ReadChapter {
  readonly bookId: string
  readonly chapterNumber: number
  readonly isRead: boolean
  readonly verses: readonly ReadVerse[]
}

export interface ReadMissingChapter {
  readonly versionName: string
  /** "not_started", "downloading", "paused" or "downloaded". */
  readonly downloadStatus: string
  /** From 0 to 1. */
  readonly progress: number
  readonly versionSizeInBytes: number | null | undefined
}

export interface ReaderSettings {
  /** In sp, drawn as CSS pixels. */
  readonly fontSize: number
  /** The ReaderFont name ("LORA"). */
  readonly font: string
  readonly isVerticalReadingEnabled: boolean
  readonly isNoteIconEnabled: boolean
}

export interface ReadVerseFocus {
  readonly bookId: string
  readonly chapterNumber: number
  readonly verseNumbers: readonly number[]
}

/** What one chapter's study entry costs: kind is "generated", "pro" or "free" (freeLeft says how many are left). */
export interface ReadStudyBadge {
  readonly bookId: string
  readonly chapterNumber: number
  readonly kind: string
  readonly freeLeft: number
}

/*
 * Why: the keys of the shared ReaderMoreOption the web's menu offers, typed so a misspelled one doesn't compile. The
 * reading ruler's isn't among them, since the web reader doesn't draw the ruler.
 */
export type ReaderMoreOptionKey = 'annotations' | 'bible_versions' | 'vertical_reading'

export interface ReadState {
  /** The route's chapter, which the bottom bar acts on. */
  readonly bookId: string
  readonly chapterNumber: number
  readonly isChapterRead: boolean
  readonly previous: ReadChapterLink | null | undefined
  readonly next: ReadChapterLink | null | undefined
  /** null while the selected Bible version loads. */
  readonly versionAbbreviation: string | null | undefined
  /** "loading", "success", "unknown_error" or "chapter_not_found". */
  readonly content: string
  readonly chapters: readonly ReadChapter[]
  readonly missingChapter: ReadMissingChapter | null | undefined
  readonly settings: ReaderSettings
  readonly isLoadingPreviousChapter: boolean
  readonly isLoadingNextChapter: boolean
  readonly verseFocus: ReadVerseFocus | null | undefined
  readonly isOpeningChapterStudy: boolean
  /** What the studies of the chapter in view and of those around it cost; a chapter with nothing known is left out. */
  readonly studyBadges: readonly ReadStudyBadge[]
}

/**
 * The events the screen sends: ReadPresenter's handle methods, or a test's fake. A chapter is named by its bookId and
 * chapterNumber and a verse by its number, never by index: vertical reading adds chapters above the ones drawn.
 */
export interface ReadEvents {
  handleBackClick(): void
  handleRetryClick(): void
  handleReadToggle(): void
  handleChapterReadToggle(bookId: string, chapterNumber: number): void
  handlePreviousClick(): void
  handleNextClick(): void
  handleAppearanceClick(): void
  handleBibleVersionClick(): void
  /** The More options menu opened. */
  handleMoreOptionsClick(): void
  handleMoreOptionSelect(option: ReaderMoreOptionKey): void
  handleDownloadClick(): void
  handleChapterStudyClick(bookId: string, chapterNumber: number, isFromChapterEnd: boolean): void
  handleNoteClick(bookId: string, chapterNumber: number, verseNumber: number): void
  handleVisibleChapterChange(bookId: string, chapterNumber: number): void
  handleReachedStart(): void
  handleReachedEnd(): void
  handleVerseFocusShown(): void
  handleVerseClick(bookId: string, chapterNumber: number, verseNumber: number): void
}

export type { BookNames } from '@/lib/format'
