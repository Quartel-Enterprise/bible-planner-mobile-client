import { vi } from 'vitest'

import type { VerseSelectionEvents, VerseSelectionState } from './model'

export const bookNames: ReadonlyMap<string, string> = new Map([['GEN', 'Genesis']])

export function aSelection(overrides: Partial<VerseSelectionState> = {}): VerseSelectionState {
  return {
    bookId: 'GEN',
    chapterNumber: 3,
    verseNumbers: '1-2, 5',
    presets: [
      { key: 'teal', isLocked: false },
      { key: 'green', isLocked: false },
      { key: 'yellow', isLocked: false },
      { key: 'pink', isLocked: true },
      { key: 'orange', isLocked: true },
      { key: 'purple', isLocked: true },
    ],
    customColors: [],
    activeColorKey: null,
    isSelectionSaved: false,
    hasNote: false,
    customColorPicker: null,
    isProUser: false,
    ...overrides,
  }
}

export function fakeEvents() {
  return {
    handleClose: vi.fn<() => void>(),
    handleColorClick: vi.fn<(colorKey: string) => void>(),
    handleLockedColorClick: vi.fn<() => void>(),
    handleCustomColorRemoveClick: vi.fn<(colorKey: string) => void>(),
    handleCustomColorPickerOpen: vi.fn<() => void>(),
    handleCustomColorChange: vi.fn<(hue: number, lightness: number) => void>(),
    handleCustomColorApply: vi.fn<() => void>(),
    handleCustomColorCancel: vi.fn<() => void>(),
    handleToggleSavedClick: vi.fn<() => void>(),
    handleNoteClick: vi.fn<() => void>(),
    handleShareClick: vi.fn<() => void>(),
    handleCopyClick: vi.fn<() => void>(),
  } satisfies VerseSelectionEvents
}
