import { vi } from 'vitest'

import type { AppLanguageEvents, AppLanguageSelection, ThemeSelection, ThemeSelectionEvents } from './model'

export function aThemeSelection(overrides: Partial<ThemeSelection> = {}): ThemeSelection {
  return {
    themes: [
      { theme: 'light', isActive: false },
      { theme: 'dark', isActive: true },
      { theme: 'system', isActive: false },
    ],
    isDynamicColorsOn: null,
    selectedContrast: 'standard',
    isSyncEnabled: false,
    isLoggedIn: true,
    ...overrides,
  }
}

export function fakeThemeEvents() {
  return {
    handleThemeSelect: vi.fn<(theme: string) => void>(),
    handleContrastSelect: vi.fn<(contrast: string) => void>(),
    handleDynamicColorsToggle: vi.fn<(isOn: boolean) => void>(),
    handleDynamicColorsInfoClick: vi.fn<() => void>(),
    handleSyncToggle: vi.fn<(isOn: boolean) => void>(),
    handleSyncBlockedClick: vi.fn<() => void>(),
    handleDismiss: vi.fn<() => void>(),
  } satisfies ThemeSelectionEvents
}

export function aLanguageSelection(overrides: Partial<AppLanguageSelection> = {}): AppLanguageSelection {
  return { selectedLanguage: 'en', languages: ['en', 'pt-BR', 'es'], isSyncEnabled: false, isLoggedIn: true, ...overrides }
}

export function fakeLanguageEvents() {
  return {
    handleLanguageSelect: vi.fn<(locale: string) => void>(),
    handleSyncToggle: vi.fn<(isOn: boolean) => void>(),
    handleSyncBlockedClick: vi.fn<() => void>(),
    handleDismiss: vi.fn<() => void>(),
  } satisfies AppLanguageEvents
}
