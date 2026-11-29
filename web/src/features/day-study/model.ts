import type { StudyHero, StudyTopic } from '@/features/study/model'

/*
 * The shapes of the shared library's day study types that the screen reads (JsDayStudyState and the rest of
 * DayStudyPresenter.kt), so the components take plain objects in tests and the real classes in the app.
 */

export interface StudyFact {
  readonly label: string
  readonly value: string
}

export interface DayStudy {
  readonly passageLabel: string
  readonly overview: string
  readonly chapterSummaries: readonly StudyTopic[]
  readonly takeaways: readonly string[]
  readonly contextBody: string
  readonly facts: readonly StudyFact[]
  readonly questions: readonly StudyTopic[]
}

export interface DayStudyState {
  /** The day's passages ("Genesis 1-3"), null until they load. */
  readonly passageLabel: string | null | undefined
  /** "loading", "hero", "generating", "failed" or "loaded". */
  readonly content: string
  readonly hero: StudyHero | null | undefined
  readonly currentPhaseIndex: number
  readonly isOffline: boolean
  readonly study: DayStudy | null | undefined
  /** True while a study generated earlier waits to be opened, which the screen does with the card's click. */
  readonly shouldAutoOpen: boolean
}

/** The events the screen sends: DayStudyPresenter's handle methods, or a test's fake. */
export interface DayStudyEvents {
  handleCardClick(): void
  handleRetryClick(): void
  handleAskAiClick(): void
}
