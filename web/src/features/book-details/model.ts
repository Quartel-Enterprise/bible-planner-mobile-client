/*
 * The shapes of the shared library's book details types that the screen reads (JsBookDetailsState and the rest of
 * BookDetailsPresenter.kt), so the components take plain objects in tests and the real classes in the app.
 */

export interface BookChapter {
  readonly number: number
  readonly isRead: boolean
}

export interface BookDetailsState {
  /** The BookId name ("GEN"), which loadBookNames() names. */
  readonly bookId: string
  /** The BookGroup key ("pentateuch"), which loadBookTitles() names. */
  readonly groupKey: string
  readonly chapters: readonly BookChapter[]
  /** The read share, from 0 to 1. */
  readonly progress: number
  /** The whole read percentage, from 0 to 100, as the ViewModel rounds it for every UI. */
  readonly readPercentage: number
  readonly readChaptersCount: number
  readonly totalChaptersCount: number
  readonly areAllChaptersRead: boolean
  readonly isFavorite: boolean
  readonly isSynopsisExpanded: boolean
}

/** The events the screen sends: BookDetailsPresenter's handle methods, or a test's fake. */
export interface BookDetailsEvents {
  handleBack(): void
  handleToggleFavorite(): void
  handleToggleSynopsis(): void
  handleToggleAllChapters(): void
  handleChapterClick(chapterNumber: number): void
}
