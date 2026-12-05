import type { LoginMessages } from '@/i18n/messages'
import { keyedLookup } from '@/lib/keyed'

/** The text of a LoginError key; one Kotlin adds later reads as the generic error. */
export function loginErrorText(error: string, strings: LoginMessages): string {
  return keyedLookup(strings.errors, error, strings.errors.generic)
}

/*
 * Why: each provider's own button, as its brand asks, kept in one place with its label and beside its mark
 * (ProviderLogo): Google's stays on the outlined, neutral surface with the colored G, and Apple's is black on the light
 * theme and white on the dark one (the foreground, with the page behind as its text), so neither is the app's primary.
 */
export function providerButtonClassName(provider: string): string | undefined {
  if (provider !== 'apple') return undefined
  return 'border-transparent bg-foreground text-background hover:bg-foreground/90 hover:text-background dark:border-transparent dark:bg-foreground dark:hover:bg-foreground/90'
}
