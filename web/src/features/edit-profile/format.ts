import type { AccountMessages, PhotoMessageKey } from '@/i18n/messages'

/** A snackbar key ProfilePhotoPresenter gives, translated; null for one this app doesn't know yet. */
export function photoMessageText(key: string, strings: AccountMessages): string | null {
  return Object.hasOwn(strings.photo.messages, key) ? strings.photo.messages[key as PhotoMessageKey] : null
}
