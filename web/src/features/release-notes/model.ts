/*
 * The shapes of the shared library's release notes types that the screen reads (JsReleaseNotesState and the rest of
 * ReleaseNotesPresenter.kt), so the components take plain objects in tests and the real classes in the app.
 */

export interface RelativeDate {
  /** "today", "yesterday", "tomorrow", "days_ago", "last_week", "weeks_ago", "last_month", "months_ago" or "date". */
  readonly kind: string
  /** How many days, weeks or months ago. */
  readonly count: number | null | undefined
  /** An ISO date, for the "date" kind. */
  readonly date: string | null | undefined
}

export interface ReleaseNote {
  readonly version: string
  readonly changes: readonly string[]
  /** "latest", "upcoming" or "past". */
  readonly type: string
  readonly isClickable: boolean
  readonly date: RelativeDate | null | undefined
}

export interface ReleaseNotesState {
  /** "loading", "error" or "success". */
  readonly status: string
  /** ReleaseNotesTab keys ("latest", "upcoming", "past_versions"). */
  readonly tabs: readonly string[]
  readonly currentTab: string | null | undefined
  readonly notes: readonly ReleaseNote[]
}

/** The events the screen sends: ReleaseNotesPresenter's handle methods, or a test's fake. */
export interface ReleaseNotesEvents {
  handleTabSelected(tab: string): void
  handleBackClick(): void
  handleAllReleasesClick(): void
  handleVersionClick(version: string): void
}
