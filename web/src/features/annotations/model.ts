/*
 * The shapes of the shared library's annotations types that the screen reads (JsAnnotationsState and the rest of
 * AnnotationsPresenter.kt), so the components take plain objects in tests and the real classes in the app.
 */

/** A highlight color: a preset's key ("teal"), or a custom color's hue (0 to 360) and lightness (0 to 100). */
export interface HighlightColor {
  /** The stored key, which the color filter sends back. */
  readonly key: string
  readonly preset: string | null | undefined
  readonly hue: number | null | undefined
  readonly lightness: number | null | undefined
}

export interface AnnotationItem {
  /** Tells passages apart; an item's events are sent by it. */
  readonly key: string
  readonly bookId: string
  readonly chapterNumber: number
  /** The verses as the other UIs write them ("16-17, 19"). */
  readonly verseNumbers: string
  readonly text: string
  readonly versionAbbreviation: string
  readonly highlightColor: HighlightColor | null | undefined
  readonly isSaved: boolean
  /** The note's text, null without one. */
  readonly note: string | null | undefined
}

export interface AnnotationGroup {
  /** "today", "yesterday" or "month". */
  readonly label: string
  /** 1 to 12, for a month group. */
  readonly month: number | null | undefined
  /** null for a month of the current year. */
  readonly year: number | null | undefined
  readonly items: readonly AnnotationItem[]
}

export interface AnnotationTypeFilter {
  /** "all", "highlights", "saved" or "notes". */
  readonly type: string
  readonly count: number
  readonly isSelected: boolean
}

export interface AnnotationColorFilter {
  readonly color: HighlightColor
  readonly count: number
  readonly isSelected: boolean
}

export interface AnnotationBookFilter {
  /** null for every book. */
  readonly bookId: string | null | undefined
  readonly count: number
  readonly isSelected: boolean
}

export interface AnnotationPeriodFilter {
  /** "any", "today", "last_7_days", "last_30_days" or "custom". */
  readonly period: string
  readonly count: number
  readonly isSelected: boolean
}

export interface OtherVersionAnnotations {
  readonly bibleVersionId: string
  readonly versionAbbreviation: string
  readonly count: number
}

export interface AnnotationsContent {
  readonly totalCount: number
  readonly shownCount: number
  readonly typeFilters: readonly AnnotationTypeFilter[]
  readonly colorFilters: readonly AnnotationColorFilter[]
  readonly bookFilters: readonly AnnotationBookFilter[]
  readonly periodFilters: readonly AnnotationPeriodFilter[]
  readonly selectedBookId: string | null | undefined
  readonly selectedPeriod: string
  /** ISO dates, null until a custom range is applied. */
  readonly customRangeStart: string | null | undefined
  readonly customRangeEnd: string | null | undefined
  /** An ISO date. */
  readonly today: string
  readonly hasActiveFilters: boolean
  readonly groups: readonly AnnotationGroup[]
  readonly otherVersions: readonly OtherVersionAnnotations[]
}

export interface AnnotationsState {
  /** null while the annotations load. */
  readonly content: AnnotationsContent | null | undefined
  readonly searchQuery: string
  readonly isCustomRangePickerOpen: boolean
  /** The passage the removal dialog asks about, null while it is closed. */
  readonly pendingRemoval: AnnotationItem | null | undefined
}

/** The events the screen sends: AnnotationsPresenter's handle methods, or a test's fake. */
export interface AnnotationsEvents {
  handleBackClick(): void
  handleSearchQueryChange(query: string): void
  handleSearchClear(): void
  handleTypeFilterClick(type: string): void
  handleColorFilterClick(colorKey: string): void
  handleBookMenuOpen(): void
  handlePeriodMenuOpen(): void
  handleFilterMenuDismiss(): void
  handleBookSelect(bookId: string | null): void
  handlePeriodSelect(period: string): void
  handleCustomRangeApply(start: string, end: string | null): void
  handleCustomRangeDismiss(): void
  handleClearFilters(): void
  handleItemClick(itemKey: string): void
  handleItemMenuOpen(itemKey: string): void
  handleItemMenuDismiss(): void
  handleOpenInChapterClick(itemKey: string): void
  handleNoteClick(itemKey: string): void
  handleShareClick(itemKey: string): void
  handleRemoveClick(itemKey: string): void
  handleRemoveConfirm(): void
  handleRemoveCancel(): void
  handleUseVersionClick(bibleVersionId: string, isEmptyState: boolean): void
}

export type { BookNames } from '@/lib/format'
