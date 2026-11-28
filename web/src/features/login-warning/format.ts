import type { LoginWarningMessages } from '@/i18n/messages'
import { keyedLookup } from '@/lib/keyed'

/** The message for a LoginWarningReason key; one Kotlin adds later falls back to the purchase's. */
export function loginWarningMessage(reason: string, strings: LoginWarningMessages): string {
  return keyedLookup(strings.messages, reason, strings.messages.purchase)
}
