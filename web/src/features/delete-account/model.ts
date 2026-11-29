/*
 * The shapes of the shared library's delete account types that the dialog reads (JsDeleteAccountState and the rest of
 * DeleteAccountPresenter.kt), so the components take plain objects in tests and the real classes in the app.
 */

export interface DeleteAccountState {
  /** "idle", "deleting" or "deleted". */
  readonly status: string
  /** "deleting_data" or "closing_account", while deleting. */
  readonly phase: string | null | undefined
  readonly confirmationText: string
  readonly isConfirmEnabled: boolean
  /** "app_store", "play_store" or "web", for a Pro subscriber only. */
  readonly subscriptionStore: string | null | undefined
  /** The word to type, null while it loads. */
  readonly confirmationKeyword: string | null | undefined
}

/** The events the dialog sends: DeleteAccountPresenter's handle methods, or a test's fake. */
export interface DeleteAccountEvents {
  handleConfirmationTextChange(text: string): void
  handleConfirm(): void
  handleCancel(): void
  handleDismiss(): void
}
