/*
 * The shapes of the shared library's login types that the sheet reads (JsLoginState and the rest of
 * LoginPresenter.kt), so the components take plain objects in tests and the real classes in the app.
 */

export interface LoginState {
  /** The LoginProvider keys ("google", "apple"), in the order to show them. */
  readonly providers: readonly string[]
  /** The provider whose sign-in is starting, null when none is. */
  readonly loadingProvider: string | null | undefined
  /** The LoginError key of the last try ("connection", "email_required", "generic"), null when it didn't fail. */
  readonly error: string | null | undefined
}

export interface LoginLinks {
  readonly termsOfServiceUrl: string
  readonly privacyPolicyUrl: string
}

/** The events the sheet sends: LoginPresenter's handle methods, or a test's fake. */
export interface LoginEvents {
  handleProviderClick(provider: string): void
  handleNotNow(): void
  handleDismiss(): void
}
