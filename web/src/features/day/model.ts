import type { StudyHero } from '@/features/study/model'

/*
 * The shapes of the shared library's day types that the screen reads (JsDayLoaded and the rest of DayPresenter.kt), so
 * the components take plain objects in tests and the real classes in the app.
 */

export interface DayPassageRow {
  readonly bookId: string
  /** null for a whole book. */
  readonly chapterNumber: number | null | undefined
  readonly startVerse: number | null | undefined
  readonly endVerse: number | null | undefined
  readonly isRead: boolean
}

export interface DayDatePicker {
  /** "date" or "time" while the ViewModel shows the editor, null while it is closed. */
  readonly visiblePicker: string | null | undefined
  /** An ISO date. */
  readonly initialDate: string
  readonly initialHour: number
  readonly initialMinute: number
  /** An ISO date: the last day the completed date can be. */
  readonly latestSelectableDate: string
}

export interface DayLoaded {
  readonly dayIndex: number
  readonly weekNumber: number
  readonly dayNumber: number
  readonly isRead: boolean
  /** An ISO date. */
  readonly plannedReadDate: string | null | undefined
  /** A local date and time ("2026-01-31T07:05"), null until the day is read. */
  readonly readDate: string | null | undefined
  readonly completedPassagesCount: number
  readonly totalPassagesCount: number
  readonly notes: string
  readonly passageRows: readonly DayPassageRow[]
  readonly datePicker: DayDatePicker
}

/**
 * The day study's card (JsDayStudyCard): hero is null while it loads; isGenerating says the study is being written,
 * in the phase currentPhaseIndex.
 */
export interface DayStudyCard {
  readonly hero: StudyHero | null | undefined
  readonly isGenerating: boolean
  readonly currentPhaseIndex: number
}

/** A snackbar: key is "failed_to_toggle_chapter", "nothing_to_delete", or "text" for a written message. */
export interface DayMessage {
  readonly key: string
  readonly text: string | null | undefined
}

/** The events the screen sends: DayPresenter's handle methods, or a test's fake. */
export interface DayEvents {
  handlePassageReadToggle(rowIndex: number): void
  handlePassageClick(rowIndex: number): void
  handleDayReadToggle(): void
  handleEditDateClick(): void
  handleDismissPicker(): void
  handleEditReadDate(date: string, hour: number, minute: number): void
  handleNotesChange(notes: string): void
  handleNotesFocus(): void
  handleNotesClear(): void
  handleBackClick(): void
  handleAskAiClick(): void
  handleStudyCardClick(): void
}

export type { BookNames } from '@/lib/format'
