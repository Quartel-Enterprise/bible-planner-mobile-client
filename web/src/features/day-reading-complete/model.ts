import type { Passage } from '@/features/reading-plan/model'

/*
 * The shapes of the shared library's day reading complete types that the sheet reads (JsDayReadingCompleteState and
 * the rest of DayReadingCompletePresenter.kt), so the components take plain objects in tests and the real classes in
 * the app.
 */

export interface StudyCta {
  /** "free_with_quota", "free_exhausted" or "pro". */
  readonly kind: string
  readonly remaining: number
  readonly limit: number
  readonly isRewardedUnlockOffered: boolean
}

export interface DayReadingCompleteState {
  /** The DayTimingState key: "on_time", "overdue" or "early". */
  readonly timing: string
  /** An ISO date ("2026-03-03"), null when the plan has no date for the day. */
  readonly plannedReadDate: string | null | undefined
  readonly passages: readonly Passage[]
  readonly chapterCount: number
  /** null while the study's plan loads. */
  readonly cta: StudyCta | null | undefined
}

/** The events the sheet sends: DayReadingCompletePresenter's handle methods, or a test's fake. */
export interface DayReadingCompleteEvents {
  handleCtaClick(readingLabel: string): void
  handleDismiss(): void
  handleNeverShowAgain(): void
}
