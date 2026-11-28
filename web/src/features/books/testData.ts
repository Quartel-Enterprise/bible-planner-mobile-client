import { vi } from 'vitest'

import type { BookTitles } from '@/bridge/useBookTitles'
import type { Book, BookGroup, BooksEvents, BooksState } from './model'

/** Builders of the presenter's plain values, so each test states only what it is about. */

export function aBook(overrides: Partial<Book> = {}): Book {
  return {
    id: 'GEN',
    name: 'Genesis',
    chapterProgressText: '3 / 50',
    progress: 0.06,
    percentageText: '6%',
    isCompleted: false,
    isFavorite: false,
    ...overrides,
  }
}

export const genesis = aBook()
export const exodus = aBook({
  id: 'EXO',
  name: 'Exodus',
  chapterProgressText: '40 / 40',
  progress: 1,
  percentageText: '100%',
  isCompleted: true,
})
export const matthew = aBook({
  id: 'MAT',
  name: 'Matthew',
  chapterProgressText: '0 / 28',
  progress: 0,
  percentageText: '0%',
})

export function aGroup(overrides: Partial<BookGroup> = {}): BookGroup {
  return {
    key: 'pentateuch',
    testament: 'old',
    books: [genesis, exodus],
    ...overrides,
  }
}

export function aState(overrides: Partial<BooksState> = {}): BooksState {
  return {
    testament: 'all',
    searchQuery: '',
    showsTestamentToggle: true,
    groups: [aGroup(), aGroup({ key: 'gospels', testament: 'new', books: [matthew] })],
    filteredBooks: [genesis, exodus, matthew],
    filters: [
      { type: 'only_read', isSelected: false },
      { type: 'only_unread', isSelected: false },
      { type: 'favorites', isSelected: false },
    ],
    sortOrder: null,
    layout: 'list',
    ...overrides,
  }
}

export const titles: BookTitles = {
  groups: new Map([
    ['pentateuch', 'Pentateuch'],
    ['gospels', 'Gospels'],
  ]),
  testaments: new Map([
    ['old', 'Old Testament'],
    ['new', 'New Testament'],
  ]),
}

/** Stands in for BooksPresenter's handle methods. */
export function fakeEvents() {
  return {
    handleSearchQueryChange: vi.fn<(query: string) => void>(),
    handleClearSearch: vi.fn<() => void>(),
    handleTestamentSelect: vi.fn<(testament: string) => void>(),
    handleFilterToggle: vi.fn<(filter: string) => void>(),
    handleFilterMenuOpenChange: vi.fn<(isOpen: boolean) => void>(),
    handleSortOrderSelect: vi.fn<(sortOrder: string) => void>(),
    handleSortMenuOpenChange: vi.fn<(isOpen: boolean) => void>(),
    handleLayoutSelect: vi.fn<(layout: string) => void>(),
    handleFavoriteToggle: vi.fn<(bookId: string) => void>(),
    handleBookClick: vi.fn<(bookId: string) => void>(),
  } satisfies BooksEvents
}
