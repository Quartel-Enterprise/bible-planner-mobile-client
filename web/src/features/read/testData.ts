import { vi } from 'vitest'

import type { ReadChapter, ReadEvents, ReadMissingChapter, ReadState, ReadVerse, ReaderMoreOptionKey, ReaderSettings } from './model'

export const bookNames: ReadonlyMap<string, string> = new Map([
  ['GEN', 'Genesis'],
  ['EXO', 'Exodus'],
  ['RUT', 'Ruth'],
])

export function aVerse(overrides: Partial<ReadVerse> = {}): ReadVerse {
  return {
    number: 1,
    heading: null,
    text: 'In the beginning',
    highlight: null,
    hasNoteIcon: false,
    isSelected: false,
    ...overrides,
  }
}

export function aChapter(overrides: Partial<ReadChapter> = {}): ReadChapter {
  return {
    bookId: 'GEN',
    chapterNumber: 1,
    isRead: false,
    verses: [
      aVerse({ number: 1, heading: 'The Creation', text: 'In the beginning God created the heavens and the earth.' }),
      aVerse({ number: 2, text: 'The earth was without form.' }),
    ],
    ...overrides,
  }
}

export function someSettings(overrides: Partial<ReaderSettings> = {}): ReaderSettings {
  return { fontSize: 17.5, font: 'LORA', isVerticalReadingEnabled: false, isNoteIconEnabled: true, ...overrides }
}

export function aMissingChapter(overrides: Partial<ReadMissingChapter> = {}): ReadMissingChapter {
  return {
    versionName: 'King James Version',
    downloadStatus: 'not_started',
    progress: 0,
    versionSizeInBytes: null,
    ...overrides,
  }
}

export function aState(overrides: Partial<ReadState> = {}): ReadState {
  return {
    bookId: 'GEN',
    chapterNumber: 1,
    isChapterRead: false,
    previous: null,
    next: { bookId: 'GEN', chapterNumber: 2 },
    versionAbbreviation: 'KJV',
    content: 'success',
    chapters: [aChapter()],
    missingChapter: null,
    settings: someSettings(),
    isLoadingPreviousChapter: false,
    isLoadingNextChapter: false,
    verseFocus: null,
    isOpeningChapterStudy: false,
    studyBadges: [],
    ...overrides,
  }
}

export function fakeEvents() {
  return {
    handleBackClick: vi.fn<() => void>(),
    handleRetryClick: vi.fn<() => void>(),
    handleReadToggle: vi.fn<() => void>(),
    handleChapterReadToggle: vi.fn<(bookId: string, chapterNumber: number) => void>(),
    handlePreviousClick: vi.fn<() => void>(),
    handleNextClick: vi.fn<() => void>(),
    handleAppearanceClick: vi.fn<() => void>(),
    handleBibleVersionClick: vi.fn<() => void>(),
    handleMoreOptionsClick: vi.fn<() => void>(),
    handleMoreOptionSelect: vi.fn<(option: ReaderMoreOptionKey) => void>(),
    handleDownloadClick: vi.fn<() => void>(),
    handleChapterStudyClick: vi.fn<(bookId: string, chapterNumber: number, isFromChapterEnd: boolean) => void>(),
    handleNoteClick: vi.fn<(bookId: string, chapterNumber: number, verseNumber: number) => void>(),
    handleVisibleChapterChange: vi.fn<(bookId: string, chapterNumber: number) => void>(),
    handleReachedStart: vi.fn<() => void>(),
    handleReachedEnd: vi.fn<() => void>(),
    handleVerseFocusShown: vi.fn<() => void>(),
    handleVerseClick: vi.fn<(bookId: string, chapterNumber: number, verseNumber: number) => void>(),
  } satisfies ReadEvents
}
