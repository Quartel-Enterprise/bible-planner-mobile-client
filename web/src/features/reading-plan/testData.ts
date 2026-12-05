import { vi } from 'vitest'

import type {
  Passage,
  PlanDay,
  PlanDayRef,
  PlanStatus,
  ReadingPlanEvents,
  ReadingPlanLoaded,
  ReadingPlanState,
  Week,
  WeekSection,
} from './model'

/** Builders of the presenter's plain values, so each test states only what it is about. */

export const genesis: Passage = { bookId: 'GEN', chapterRanges: '1-3' }

export const bookNames: ReadonlyMap<string, string> = new Map([
  ['GEN', 'Genesis'],
  ['EXO', 'Exodus'],
  ['RUT', 'Ruth'],
])

export function aDay(overrides: Partial<PlanDay> = {}): PlanDay {
  return {
    number: 1,
    globalIndex: 1,
    isRead: false,
    isToday: false,
    isOverdue: false,
    isActive: false,
    isAccented: false,
    shouldShowYear: false,
    plannedReadDate: '2026-01-05',
    passages: [genesis],
    ...overrides,
  }
}

export function aWeek(overrides: Partial<Week> = {}): Week {
  return {
    number: 1,
    readDaysCount: 0,
    totalDays: 1,
    isExpanded: true,
    days: [aDay()],
    ...overrides,
  }
}

export function aSection(overrides: Partial<WeekSection> = {}): WeekSection {
  return {
    group: 'current',
    weeks: [aWeek()],
    totalWeeks: null,
    isExpanded: true,
    ...overrides,
  }
}

export function aDayRef(overrides: Partial<PlanDayRef> = {}): PlanDayRef {
  return {
    weekNumber: 1,
    dayNumber: 1,
    globalIndex: 1,
    passages: [genesis],
    plannedReadDate: '2026-01-05',
    ...overrides,
  }
}

export function aStatus(overrides: Partial<PlanStatus> = {}): PlanStatus {
  return {
    mode: 'on_track',
    nextDay: aDayRef(),
    todayDay: aDayRef(),
    totalDays: 365,
    shownStreakDays: 0,
    daysAhead: 0,
    daysBehind: 0,
    daysSinceLastRead: null,
    ...overrides,
  }
}

export function aLoaded(overrides: Partial<ReadingPlanLoaded> = {}): ReadingPlanLoaded {
  return {
    progress: 12.5,
    readDaysCount: 10,
    totalDaysCount: 365,
    motivation: { key: 'overall_early_start', bookId: null },
    status: aStatus(),
    sections: [aSection()],
    flashTargetGlobalIndex: 0,
    ...overrides,
  }
}

export function aState(overrides: Partial<ReadingPlanState> = {}): ReadingPlanState {
  return {
    plan: 'chronological',
    loaded: aLoaded(),
    scrollToWeekNumber: 0,
    scrollToWeekIsAutomatic: false,
    ...overrides,
  }
}

/** Stands in for ReadingPlanPresenter's handle methods. */
export function fakeEvents() {
  return {
    handlePlanClick: vi.fn<(plan: string) => void>(),
    handleWeekExpandClick: vi.fn<(weekNumber: number) => void>(),
    handleDayReadClick: vi.fn<(weekNumber: number, dayNumber: number) => void>(),
    handleDayClick: vi.fn<(weekNumber: number, dayNumber: number) => void>(),
    handleResumeReadingClick: vi.fn<(weekNumber: number, dayNumber: number) => void>(),
    handleToggleUpcomingExpanded: vi.fn<() => void>(),
    handleToggleCompletedExpanded: vi.fn<() => void>(),
    handleSkipToTodayClick: vi.fn<() => void>(),
    handleScrollToWeekCompleted: vi.fn<() => void>(),
    handleFlashCompleted: vi.fn<() => void>(),
  } satisfies ReadingPlanEvents
}
