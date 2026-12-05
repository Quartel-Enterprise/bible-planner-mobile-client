/*
 * The shapes of the shared library's login types that the sheet reads (JsLoginState and the rest of
 * LoginPresenter.kt), so the components take plain objects in tests and the real classes in the app.
 */

import type { LegalLinks } from '@/components/LegalLink'

export interface LoginState {
  /** The LoginProvider keys ("google", "apple"), in the order to show them. */
  readonly providers: readonly string[]
  /** The provider whose sign-in is starting, null when none is. */
  readonly loadingProvider: string | null | undefined
  /** The LoginError key of the last try ("connection", "email_required", "generic"), null when it didn't fail. */
  readonly error: string | null | undefined
}

/** Where the legal texts are, as LoginPresenter gives them. */
export type LoginLinks = LegalLinks

/** The events the sheet sends: LoginPresenter's handle methods, or a test's fake. */
export interface LoginEvents {
  handleProviderClick(provider: string): void
  handleNotNow(): void
  handleDismiss(): void
}
