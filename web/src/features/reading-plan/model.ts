/*
 * The shapes of the shared library's reading plan types that the screen reads (JsReadingPlanState and the rest of
 * ReadingPlanPresenter.kt), so the components take plain objects in tests and the real classes in the app.
 */

export interface Passage {
  readonly bookId: string
  readonly chapterRanges: string | null | undefined
}

export interface PlanDayRef {
  readonly weekNumber: number
  readonly dayNumber: number
  readonly globalIndex: number
  readonly passages: readonly Passage[]
  readonly plannedReadDate: string | null | undefined
}

export interface PlanStatus {
  readonly mode: string
  readonly nextDay: PlanDayRef | null | undefined
  readonly todayDay: PlanDayRef | null | undefined
  readonly totalDays: number
  readonly shownStreakDays: number
  readonly daysAhead: number
  readonly daysBehind: number
  readonly daysSinceLastRead: number | null | undefined
}

export interface PlanDay {
  readonly number: number
  readonly globalIndex: number
  readonly isRead: boolean
  readonly isToday: boolean
  readonly isOverdue: boolean
  readonly isActive: boolean
  readonly isAccented: boolean
  readonly shouldShowYear: boolean
  readonly plannedReadDate: string | null | undefined
  readonly passages: readonly Passage[]
}

export interface Week {
  readonly number: number
  readonly readDaysCount: number
  readonly totalDays: number
  readonly isExpanded: boolean
  readonly days: readonly PlanDay[]
}

export interface WeekSection {
  readonly group: string
  readonly weeks: readonly Week[]
  readonly totalWeeks: number | null | undefined
  readonly isExpanded: boolean
}

export interface PlanMotivation {
  readonly key: string
  readonly bookId: string | null | undefined
}

export interface ReadingPlanLoaded {
  readonly progress: number
  readonly readDaysCount: number
  readonly totalDaysCount: number
  readonly motivation: PlanMotivation
  readonly status: PlanStatus
  readonly sections: readonly WeekSection[]
  readonly flashTargetGlobalIndex: number
}

export interface ReadingPlanState {
  readonly plan: string
  readonly loaded: ReadingPlanLoaded | null | undefined
  readonly scrollToWeekNumber: number
  readonly scrollToWeekIsAutomatic: boolean
}

/** The events the screen sends: ReadingPlanPresenter's handle methods, or a test's fake. */
export interface ReadingPlanEvents {
  handlePlanClick(plan: string): void
  handleWeekExpandClick(weekNumber: number): void
  handleDayReadClick(weekNumber: number, dayNumber: number): void
  handleDayClick(weekNumber: number, dayNumber: number): void
  handleToggleUpcomingExpanded(): void
  handleToggleCompletedExpanded(): void
  handleSkipToTodayClick(): void
  handleScrollToWeekCompleted(): void
  handleFlashCompleted(): void
}

/** Book names by BookId name ("GEN"), from the shared resources. */
export type BookNames = ReadonlyMap<string, string>
