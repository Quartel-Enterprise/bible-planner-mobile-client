/*
 * The shapes of the shared library's books types that the screen reads (JsBooksState and the rest of
 * BooksPresenter.kt), so the components take plain objects in tests and the real classes in the app.
 */

export interface Book {
  readonly id: string
  readonly name: string
  readonly chapterProgressText: string
  readonly progress: number
  readonly percentageText: string
  readonly isCompleted: boolean
  readonly isFavorite: boolean
}

export interface BookGroup {
  readonly key: string
  readonly testament: string
  readonly books: readonly Book[]
}

export interface BookFilter {
  readonly type: string
  readonly isSelected: boolean
}

export interface BooksState {
  readonly testament: string
  readonly searchQuery: string
  readonly showsTestamentToggle: boolean
  readonly groups: readonly BookGroup[]
  readonly filteredBooks: readonly Book[]
  readonly filters: readonly BookFilter[]
  readonly sortOrder: string | null | undefined
  readonly layout: string
}

/** The events the screen sends: BooksPresenter's handle methods, or a test's fake. */
export interface BooksEvents {
  handleSearchQueryChange(query: string): void
  handleClearSearch(): void
  handleTestamentSelect(testament: string): void
  handleFilterToggle(filter: string): void
  handleFilterMenuOpenChange(isOpen: boolean): void
  handleSortOrderSelect(sortOrder: string): void
  handleSortMenuOpenChange(isOpen: boolean): void
  handleLayoutSelect(layout: string): void
  handleFavoriteToggle(bookId: string): void
  handleBookClick(bookId: string): void
}
