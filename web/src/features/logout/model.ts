/*
 * The shapes of the shared library's sign out types that the dialog reads (JsLogoutState and the rest of
 * LogoutPresenter.kt), so the components take plain objects in tests and the real classes in the app.
 */

export interface LogoutState {
  /** "idle", "loading" or "pending_changes_error". */
  readonly status: string
  /** "syncing" or "ending_session", while loading. */
  readonly phase: string | null | undefined
}

/** The events the dialog sends: LogoutPresenter's handle methods, or a test's fake. */
export interface LogoutEvents {
  handleConfirm(): void
  handleForceLogout(): void
  handleCancel(): void
  handleDismiss(): void
}
