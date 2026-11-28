import type { PaywallTeaserMessages, PaywallTeaserReasonKey } from '@/i18n/messages'

/** The copy for a PaywallTeaserReason key; one Kotlin adds later falls back to the chapter study's. */
export function paywallTeaserCopy(
  reason: string,
  strings: PaywallTeaserMessages,
): PaywallTeaserMessages['reasons'][PaywallTeaserReasonKey] {
  return Object.hasOwn(strings.reasons, reason)
    ? strings.reasons[reason as PaywallTeaserReasonKey]
    : strings.reasons.chapter_study_limit
}
