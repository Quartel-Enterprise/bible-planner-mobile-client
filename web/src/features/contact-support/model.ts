/*
 * The shape of the shared library's JsContactSupportState that the sheet reads, so the components take plain objects
 * in tests and the real class in the app.
 */
export interface ContactSupport {
  readonly supportEmail: string
  readonly appVersion: string
  /** "android", "ios", "desktop" or "web". */
  readonly platform: string
  /** A locale tag, null while it loads. */
  readonly language: string | null | undefined
  /** The signed in user's address, null when nobody is signed in. */
  readonly accountEmail: string | null | undefined
  /** "loading", "free", "pro", or "none" where the platform has no billing. */
  readonly subscription: string
}

/** The events the sheet sends: ContactSupportPresenter's handle methods, or a test's fake. */
export interface ContactSupportEvents {
  handleSendEmailClick(): void
  handleCopyEmailClick(): void
  handleDismiss(): void
}
