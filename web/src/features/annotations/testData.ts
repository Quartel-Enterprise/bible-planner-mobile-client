import { vi } from 'vitest'

import type {
  AnnotationGroup,
  AnnotationItem,
  AnnotationsContent,
  AnnotationsEvents,
  AnnotationsState,
  BookNames,
  HighlightColor,
} from './model'

/** Builders of the presenter's plain values, so each test states only what it is about. */

export const bookNames: BookNames = new Map([
  ['JHN', 'John'],
  ['GEN', 'Genesis'],
])

export const yellow: HighlightColor = { key: 'yellow', preset: 'yellow', hue: null, lightness: null }
export const customColor: HighlightColor = { key: 'c:200:50', preset: null, hue: 200, lightness: 50 }

export function anItem(overrides: Partial<AnnotationItem> = {}): AnnotationItem {
  return {
    key: 'arc-JHN-3-16',
    bookId: 'JHN',
    chapterNumber: 3,
    verseNumbers: '16-17',
    text: 'For God so loved the world',
    versionAbbreviation: 'ARC',
    highlightColor: yellow,
    isSaved: false,
    note: null,
    ...overrides,
  }
}

export const highlighted = anItem()
export const noted = anItem({
  key: 'arc-GEN-3-15',
  bookId: 'GEN',
  verseNumbers: '15',
  text: 'And I will put enmity',
  highlightColor: null,
  note: 'First promise',
})

export function aGroup(overrides: Partial<AnnotationGroup> = {}): AnnotationGroup {
  return { label: 'today', month: null, year: null, items: [highlighted], ...overrides }
}

export function aContent(overrides: Partial<AnnotationsContent> = {}): AnnotationsContent {
  return {
    totalCount: 2,
    shownCount: 2,
    typeFilters: [
      { type: 'all', count: 2, isSelected: true },
      { type: 'highlights', count: 1, isSelected: false },
      { type: 'saved', count: 0, isSelected: false },
      { type: 'notes', count: 1, isSelected: false },
    ],
    colorFilters: [
      { color: yellow, count: 1, isSelected: false },
      { color: customColor, count: 0, isSelected: false },
    ],
    bookFilters: [
      { bookId: null, count: 2, isSelected: true },
      { bookId: 'GEN', count: 1, isSelected: false },
      { bookId: 'JHN', count: 1, isSelected: false },
    ],
    periodFilters: [
      { period: 'any', count: 2, isSelected: true },
      { period: 'today', count: 1, isSelected: false },
      { period: 'custom', count: 0, isSelected: false },
    ],
    selectedBookId: null,
    selectedPeriod: 'any',
    customRangeStart: null,
    customRangeEnd: null,
    today: '2026-09-26',
    hasActiveFilters: false,
    groups: [aGroup(), aGroup({ label: 'month', month: 8, year: null, items: [noted] })],
    otherVersions: [],
    ...overrides,
  }
}

export function aState(overrides: Partial<AnnotationsState> = {}): AnnotationsState {
  return {
    content: aContent(),
    searchQuery: '',
    isCustomRangePickerOpen: false,
    pendingRemoval: null,
    ...overrides,
  }
}

export function fakeEvents() {
  return {
    handleBackClick: vi.fn<() => void>(),
    handleSearchQueryChange: vi.fn<(query: string) => void>(),
    handleSearchClear: vi.fn<() => void>(),
    handleTypeFilterClick: vi.fn<(type: string) => void>(),
    handleColorFilterClick: vi.fn<(colorKey: string) => void>(),
    handleBookMenuOpen: vi.fn<() => void>(),
    handlePeriodMenuOpen: vi.fn<() => void>(),
    handleFilterMenuDismiss: vi.fn<() => void>(),
    handleBookSelect: vi.fn<(bookId: string | null) => void>(),
    handlePeriodSelect: vi.fn<(period: string) => void>(),
    handleCustomRangeApply: vi.fn<(start: string, end: string | null) => void>(),
    handleCustomRangeDismiss: vi.fn<() => void>(),
    handleClearFilters: vi.fn<() => void>(),
    handleItemClick: vi.fn<(itemKey: string) => void>(),
    handleItemMenuOpen: vi.fn<(itemKey: string) => void>(),
    handleItemMenuDismiss: vi.fn<() => void>(),
    handleOpenInChapterClick: vi.fn<(itemKey: string) => void>(),
    handleNoteClick: vi.fn<(itemKey: string) => void>(),
    handleShareClick: vi.fn<(itemKey: string) => void>(),
    handleRemoveClick: vi.fn<(itemKey: string) => void>(),
    handleRemoveConfirm: vi.fn<() => void>(),
    handleRemoveCancel: vi.fn<() => void>(),
    handleUseVersionClick: vi.fn<(bibleVersionId: string, isEmptyState: boolean) => void>(),
  } satisfies AnnotationsEvents
}
