/*
 * The shapes of the shared library's paywall types that the screen reads (JsPaywallState and the rest of
 * PaywallPresenter.kt), so the components take plain objects in tests and the real classes in the app.
 */

import type { LegalLinks } from '@/components/LegalLink'

export interface PaywallPlan {
  /** The SubscriptionPlanType key ("monthly", "annual"). */
  readonly type: string
  readonly isSelected: boolean
  /** The store's formatted price for one period. */
  readonly priceDescription: string
  /** What the plan saves against the other, null when it saves nothing. */
  readonly savePercentage: number | null | undefined
}

export interface PremiumFeature {
  /** The FixedPremiumFeature key ("ai_day_study"...) or "unlimited_notes". */
  readonly key: string
  /** The free plan's note limit, for "unlimited_notes" only. */
  readonly maxFreeNotes: number | null | undefined
}

export interface PaywallState {
  /** "loading", "success" or "error". */
  readonly status: string
  readonly plans: readonly PaywallPlan[]
  readonly features: readonly PremiumFeature[]
  readonly isPurchasing: boolean
  /** Where the payment goes ("Stripe" on the web). */
  readonly storeName: string
}

/** A failed purchase or restore, as PaywallPresenter.observeError hands it over. */
export interface PaywallError {
  /** The PaywallError key ("purchase_cancelled", "network"...). */
  readonly error: string
  readonly storeName: string
}

/** Where the legal texts are, as PaywallPresenter gives them. */
export type PaywallLinks = LegalLinks

/** The events the screen sends: PaywallPresenter's handle methods, or a test's fake. */
export interface PaywallEvents {
  handlePlanSelect(type: string): void
  handleSubscribe(): void
  handleRestore(): void
  /** Loads the plans again; the ViewModel takes it only after they failed to load. */
  handleRetry(): void
  /** Opens a legal text, by its PaywallLegalLink key, which the presenter ignores when it names no link. */
  handleLegalLinkClick(link: 'terms_of_service' | 'privacy_policy'): void
  handleBack(): void
}
