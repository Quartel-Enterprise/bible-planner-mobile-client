import { vi } from 'vitest'

import type { ChapterStudy, ChapterStudyEvents, ChapterStudyState } from './model'

export function fakeChapterStudyEvents() {
  return {
    handleGenerateClick: vi.fn<() => void>(),
    handleRetryClick: vi.fn<() => void>(),
    handleOutlineSectionClick: vi.fn<(index: number) => void>(),
    handleShareKeyVerseClick: vi.fn<() => void>(),
    handleCrossReferenceClick: vi.fn<(index: number) => void>(),
    handleAskAiClick: vi.fn<() => void>(),
  } satisfies ChapterStudyEvents
}

export function aChapterStudy(overrides: Partial<ChapterStudy> = {}): ChapterStudy {
  return {
    summary: 'God so loved the world.',
    context: 'Jesus talks with Nicodemus at night.',
    outline: [
      { verses: '1-15', title: 'Born again' },
      { verses: '16-21', title: 'God so loved the world' },
    ],
    peopleAndPlaces: ['Nicodemus', 'Jerusalem'],
    keyVerse: { verses: '16', note: 'The gospel in one verse', text: 'For God so loved the world…' },
    crossReferences: [{ bookId: 'ROM', chapterNumber: 5, verses: '8' }],
    reflectionQuestions: ['What does it mean to be born again?'],
    ...overrides,
  }
}

export function aChapterStudyState(overrides: Partial<ChapterStudyState> = {}): ChapterStudyState {
  return {
    bookId: 'JHN',
    chapterNumber: 3,
    content: 'loaded',
    hero: null,
    currentPhaseIndex: 0,
    isOffline: false,
    study: aChapterStudy(),
    ...overrides,
  }
}
