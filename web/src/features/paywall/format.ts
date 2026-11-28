import type { PaywallErrorKey, PaywallMessages, PaywallPlanKey } from '@/i18n/messages'
import type { PaywallError, PaywallPlan, PremiumFeature } from './model'

/** A plan's strings; a type Kotlin adds later shows its key as its title. */
export function planStrings(type: string, strings: PaywallMessages): PaywallMessages['plans'][PaywallPlanKey] {
  return Object.hasOwn(strings.plans, type)
    ? strings.plans[type as PaywallPlanKey]
    : { title: type, description: '', perPeriod: '', unit: '' }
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
  return Object.hasOwn(strings.features, feature.key)
    ? strings.features[feature.key as keyof PaywallMessages['features']]
    : null
}

/** The selected plan's price for the subscribe button ("$4.99/month"), null while none is selected. */
export function selectedPlanPrice(plans: readonly PaywallPlan[], strings: PaywallMessages): string | null {
  const plan = plans.find((candidate) => candidate.isSelected)
  if (!plan) return null
  const unit = planStrings(plan.type, strings).unit
  return unit ? `${plan.priceDescription}/${unit}` : plan.priceDescription
}

/** A failed purchase's or restore's text; an error Kotlin adds later reads as the unknown one. */
export function paywallErrorText(error: PaywallError, strings: PaywallMessages): string {
  const text = Object.hasOwn(strings.errors, error.error)
    ? strings.errors[error.error as PaywallErrorKey]
    : strings.errors.unknown
  return text(error.storeName)
}
