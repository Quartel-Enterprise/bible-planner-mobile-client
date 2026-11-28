import { createContext, use, type ReactNode } from 'react'

import { messages, type Locale, type Messages } from './messages'

const LocaleContext = createContext<Locale>('en')

export function I18nProvider({ locale, children }: { locale: Locale; children: ReactNode }) {
  return <LocaleContext value={locale}>{children}</LocaleContext>
}

/** The strings of the locale the nearest I18nProvider gives, English without one. */
// eslint-disable-next-line react-refresh/only-export-components -- the hook belongs with its provider
export function useMessages(): Messages {
  return messages[use(LocaleContext)]
}

/** The locale itself, for Intl formatting (dates, percentages) in the same language as the strings. */
// eslint-disable-next-line react-refresh/only-export-components -- the hook belongs with its provider
export function useLocale(): Locale {
  return use(LocaleContext)
}
