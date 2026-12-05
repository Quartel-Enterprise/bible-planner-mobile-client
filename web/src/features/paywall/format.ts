import type { PaywallMessages, PaywallPlanKey } from '@/i18n/messages'
import { keyedLookup } from '@/lib/keyed'
import type { PaywallError, PaywallPlan, PremiumFeature } from './model'

/** A plan's strings; a type Kotlin adds later shows its key as its title. */
export function planStrings(type: string, strings: PaywallMessages): PaywallMessages['plans'][PaywallPlanKey] {
  return keyedLookup(strings.plans, type, { title: type, description: '', perPeriod: '', unit: '' })
}

/** A feature's title and description, or null for a key Kotlin adds later. */
export function featureText(
  feature: PremiumFeature,
  strings: PaywallMessages,
): { title: string; description: string } | null {
  if (feature.key === 'unlimited_notes') {
    return {
      title: strings.unlimitedNotes.title,
      description: strings.unlimitedNotes.description(feature.maxFreeNotes ?? 0),
    }
  }
  return keyedLookup(strings.features, feature.key, null)
}

/** What the purchase's texts say about the selected plan. */
export interface SelectedPlanText {
  /** Its price for the subscribe button ("$4.99/month"). */
  readonly price: string
  /** That it renews at its price each period until cancelled; null for a plan type with no period to word it. */
  readonly renewal: string | null
}

/** The selected plan's price and renewal texts, null while none is selected. */
export function selectedPlanText(plans: readonly PaywallPlan[], strings: PaywallMessages): SelectedPlanText | null {
  const plan = plans.find((candidate) => candidate.isSelected)
  if (!plan) return null
  const { unit, perPeriod } = planStrings(plan.type, strings)
  return {
    price: unit ? `${plan.priceDescription}/${unit}` : plan.priceDescription,
    renewal: perPeriod ? strings.autoRenewal(plan.priceDescription, perPeriod) : null,
  }
}

/** A failed purchase's or restore's text; an error Kotlin adds later reads as the unknown one. */
export function paywallErrorText(error: PaywallError, strings: PaywallMessages): string {
  return keyedLookup(strings.errors, error.error, strings.errors.unknown)(error.storeName)
}
