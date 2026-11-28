/*
 * The shapes of the shared library's theme and app language types that the sheets read (JsThemeSelectionState and
 * JsAppLanguageState), so the components take plain objects in tests and the real classes in the app.
 */

export interface ThemeOption {
  /** "light", "dark" or "system". */
  readonly theme: string
  readonly isActive: boolean
}

export interface ThemeSelection {
  readonly themes: readonly ThemeOption[]
  /** null where the platform has no dynamic colors, as on the web. */
  readonly isDynamicColorsOn: boolean | null | undefined
  /** "standard", "medium" or "high". */
  readonly selectedContrast: string
  readonly isSyncEnabled: boolean
  readonly isLoggedIn: boolean
}

/** Saving a preference to the account: the switch's events, shared by both sheets. */
export interface SyncEvents {
  handleSyncToggle(isOn: boolean): void
  handleSyncBlockedClick(): void
}

/** The events the theme sheet sends: ThemeSelectionPresenter's handle methods, or a test's fake. */
export interface ThemeSelectionEvents extends SyncEvents {
  handleThemeSelect(theme: string): void
  handleContrastSelect(contrast: string): void
  handleDynamicColorsToggle(isOn: boolean): void
  handleDynamicColorsInfoClick(): void
  handleDismiss(): void
}

export interface AppLanguageSelection {
  /** A locale tag: "en", "pt-BR" or "es". */
  readonly selectedLanguage: string
  readonly languages: readonly string[]
  readonly isSyncEnabled: boolean
  readonly isLoggedIn: boolean
}

/** The events the app language sheet sends: AppLanguagePresenter's handle methods, or a test's fake. */
export interface AppLanguageEvents extends SyncEvents {
  handleLanguageSelect(locale: string): void
  handleDismiss(): void
}
