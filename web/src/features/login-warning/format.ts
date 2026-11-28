import type { LoginWarningMessages, LoginWarningReasonKey } from '@/i18n/messages'

/** The message for a LoginWarningReason key; one Kotlin adds later falls back to the purchase's. */
export function loginWarningMessage(reason: string, strings: LoginWarningMessages): string {
  return Object.hasOwn(strings.messages, reason)
    ? strings.messages[reason as LoginWarningReasonKey]
    : strings.messages.purchase
}
