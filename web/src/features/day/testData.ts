import { vi } from 'vitest'

import { aHero } from '@/features/study/testData'
import type { DayDatePicker, DayEvents, DayLoaded, DayPassageRow, DayStudyCard } from './model'

export const bookNames: ReadonlyMap<string, string> = new Map([
  ['GEN', 'Genesis'],
  ['OBA', 'Obadiah'],
])

export function aRow(overrides: Partial<DayPassageRow> = {}): DayPassageRow {
  return { bookId: 'GEN', chapterNumber: 1, startVerse: null, endVerse: null, isRead: false, ...overrides }
}

export function aDatePicker(overrides: Partial<DayDatePicker> = {}): DayDatePicker {
  return {
    visiblePicker: null,
    initialDate: '2026-01-05',
    initialHour: 7,
    initialMinute: 5,
    latestSelectableDate: '2026-01-10',
    ...overrides,
  }
}

export function aDay(overrides: Partial<DayLoaded> = {}): DayLoaded {
  return {
    dayIndex: 12,
    weekNumber: 2,
    dayNumber: 5,
    isRead: false,
    plannedReadDate: '2026-01-05',
    readDate: null,
    completedPassagesCount: 1,
    totalPassagesCount: 3,
    notes: '',
    passageRows: [
      aRow({ chapterNumber: 1, isRead: true }),
      aRow({ chapterNumber: 2, startVerse: 1, endVerse: 17 }),
      aRow({ bookId: 'OBA', chapterNumber: null }),
    ],
    datePicker: aDatePicker(),
    ...overrides,
  }
}

export function fakeEvents() {
  return {
    handlePassageReadToggle: vi.fn<(rowIndex: number) => void>(),
    handlePassageClick: vi.fn<(rowIndex: number) => void>(),
    handleDayReadToggle: vi.fn<() => void>(),
    handleEditDateClick: vi.fn<() => void>(),
    handleDismissPicker: vi.fn<() => void>(),
    handleEditReadDate: vi.fn<(date: string, hour: number, minute: number) => void>(),
    handleNotesChange: vi.fn<(notes: string) => void>(),
    handleNotesFocus: vi.fn<() => void>(),
    handleNotesClear: vi.fn<() => void>(),
    handleBackClick: vi.fn<() => void>(),
    handleAskAiClick: vi.fn<() => void>(),
    handleStudyCardClick: vi.fn<() => void>(),
  } satisfies DayEvents
}

/** The day's study card: by default a study to generate with free analyses left. */
export function aStudyCard(overrides: Partial<DayStudyCard> = {}): DayStudyCard {
  return { hero: aHero(), isGenerating: false, currentPhaseIndex: 0, ...overrides }
}
