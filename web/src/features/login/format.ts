import type { LoginErrorKey, LoginMessages } from '@/i18n/messages'

/** The text of a LoginError key; one Kotlin adds later reads as the generic error. */
export function loginErrorText(error: string, strings: LoginMessages): string {
  return Object.hasOwn(strings.errors, error) ? strings.errors[error as LoginErrorKey] : strings.errors.generic
}
