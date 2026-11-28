import type { LoginMessages } from '@/i18n/messages'
import { keyedLookup } from '@/lib/keyed'

/** The text of a LoginError key; one Kotlin adds later reads as the generic error. */
export function loginErrorText(error: string, strings: LoginMessages): string {
  return keyedLookup(strings.errors, error, strings.errors.generic)
}
