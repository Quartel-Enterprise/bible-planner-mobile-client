/*
 * The shapes of the shared library's study suggestion types that the sheet reads (JsStudySuggestionState and the rest
 * of StudySuggestionPresenter.kt), so the components take plain objects in tests and the real classes in the app.
 */

export interface StudySuggestionSettings {
  readonly isEnabled: boolean
  /** The StudySuggestionMode key ("dialog", "banner"). */
  readonly mode: string
}

export interface StudySuggestionState {
  /** null while the settings load. */
  readonly settings: StudySuggestionSettings | null | undefined
  /** Every StudySuggestionMode key, in the order to show them. */
  readonly modes: readonly string[]
  readonly isSyncEnabled: boolean
  readonly isLoggedIn: boolean
}

/*
 * The events the sheet sends: StudySuggestionPresenter's handle methods, or a test's fake. The presenter decides what a
 * mode tap means while the suggestion is off, and what the sync switch does logged out.
 */
export interface StudySuggestionEvents {
  handleToggle(isNewValueOn: boolean): void
  handleModeClick(mode: string): void
  handleSyncToggle(isNewValueOn: boolean): void
  handleDismiss(): void
}
