import type { PaywallTeaserMessages, PaywallTeaserReasonKey } from '@/i18n/messages'
import { keyedLookup } from '@/lib/keyed'

/** The copy for a PaywallTeaserReason key; one Kotlin adds later falls back to the chapter study's. */
export function paywallTeaserCopy(
  reason: string,
  strings: PaywallTeaserMessages,
): PaywallTeaserMessages['reasons'][PaywallTeaserReasonKey] {
  return keyedLookup(strings.reasons, reason, strings.reasons.chapter_study_limit)
}
