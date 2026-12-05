/*
 * The shape of the shared library's JsSubscriptionDetailsState that the dialog reads, so the components take plain
 * objects in tests and the real class in the app.
 */
export interface SubscriptionDetailsState {
  /** "loading", "loaded", or "error" when there is no Pro subscription. */
  readonly status: string
  /** The ProPlanType key ("monthly", "annual", "unknown"). */
  readonly planType: string | null | undefined
  /** A local ISO date-time ("2026-01-31T07:05"). */
  readonly purchaseDate: string | null | undefined
  readonly expirationDate: string | null | undefined
  readonly willRenew: boolean
  /** The PurchaseStore key ("app_store", "play_store", "web"). */
  readonly store: string | null | undefined
}

/** The events the dialog sends: SubscriptionDetailsPresenter's handle methods, or a test's fake. */
export interface SubscriptionDetailsEvents {
  /** Opens the page of the store where the subscription was bought; the dialog stays open. */
  handleManageSubscription(): void
  /** Closes the details, which the ViewModel tracks as a dismissal. */
  handleClose(): void
  /** Closes the "error" state (no Pro subscription to describe), which isn't tracked, as on the other UIs. */
  handleNothingToShow(): void
}
