import type { StudySuggestionMessages } from '@/i18n/messages'

/** A snackbar's text by the key StudySuggestionPresenter gives; an unknown key (one Kotlin adds later) shows nothing. */
export function studySuggestionMessageText(key: string, strings: StudySuggestionMessages): string | null {
  return Object.hasOwn(strings.messages, key) ? strings.messages[key as keyof StudySuggestionMessages['messages']] : null
}
