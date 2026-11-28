/*
 * The shapes of the shared library's Bible version types that the sheet reads (JsBibleVersionsState and the rest of
 * BibleVersionPresenter.kt), so the components take plain objects in tests and the real classes in the app.
 */

export interface BibleVersion {
  readonly id: string
  readonly name: string
  readonly isSelected: boolean
  readonly hasPendingUpdate: boolean
  /** "not_started", "downloading", "paused" or "downloaded". */
  readonly downloadStatus: string
  /** The download's share, from 0 to 1. */
  readonly progress: number
  /** The share as the apps write the percentage ("42.5"), empty unless in progress. */
  readonly progressText: string
  readonly sizeInBytes: number | null | undefined
  /** The downloaded part of sizeInBytes, null unless in progress with a size. */
  readonly downloadedBytes: number | null | undefined
}

export interface BibleVersionGroup {
  /** The Language's locale tag ("en", "pt-BR", "es"). */
  readonly language: string
  readonly versions: readonly BibleVersion[]
}

export interface BibleVersionsState {
  /** "loading", "error" or "success". */
  readonly status: string
  readonly groups: readonly BibleVersionGroup[]
}

/** The events the sheet sends: BibleVersionPresenter's handle methods, or a test's fake. */
export interface BibleVersionEvents {
  handleSelect(versionId: string): void
  handleDownload(versionId: string): void
  handlePause(versionId: string): void
  handleResume(versionId: string): void
  handleUpdate(versionId: string): void
  handleDelete(versionId: string): void
  handleRetry(): void
  handleDismiss(): void
}
