import { useEffect, useState } from 'react'

import { resolveLocale, type Locale } from '@/i18n/messages'

/** The shape of the shared library's JsAppPreferences that the page reads. */
export interface AppPreferences {
  /** "light", "dark" or "system". */
  readonly theme: string
  /** "standard", "medium" or "high". */
  readonly contrast: string
  /** The app language's tag: "en", "pt-BR" or "es". */
  readonly locale: string
}

export type ColorScheme = 'light' | 'dark'

const darkSchemeQuery = '(prefers-color-scheme: dark)'

/** The scheme a theme draws with: its own, or the system's for "system" (and an unknown theme). */
export function resolveColorScheme(theme: string, systemIsDark: boolean): ColorScheme {
  if (theme === 'light' || theme === 'dark') return theme
  return systemIsDark ? 'dark' : 'light'
}

/*
 * Why: index.css picks the tokens by these attributes, so a theme or contrast change repaints the page at once. The
 * standard contrast is the attribute's absence, as an unknown contrast is.
 */
export function applyAppearance(root: HTMLElement, scheme: ColorScheme, contrast: string) {
  root.dataset.theme = scheme
  if (contrast === 'medium' || contrast === 'high') {
    root.dataset.contrast = contrast
  } else {
    delete root.dataset.contrast
  }
}

/** Whether the system is in dark mode now, following its changes. */
function useSystemIsDark(): boolean {
  const [isDark, setIsDark] = useState(() => window.matchMedia(darkSchemeQuery).matches)
  useEffect(() => {
    const query = window.matchMedia(darkSchemeQuery)
    const onChange = () => {
      setIsDark(query.matches)
    }
    query.addEventListener('change', onChange)
    return () => {
      query.removeEventListener('change', onChange)
    }
  }, [])
  return isDark
}

/**
 * Applies the stored preferences to the page (null until they load, when the page keeps the system's scheme and the
 * browser's language) and returns the locale the strings should be in.
 */
export function useAppliedPreferences(preferences: AppPreferences | null, fallbackLocale: Locale): Locale {
  const systemIsDark = useSystemIsDark()
  const theme = preferences?.theme ?? 'system'
  const contrast = preferences?.contrast ?? 'standard'
  useEffect(() => {
    applyAppearance(document.documentElement, resolveColorScheme(theme, systemIsDark), contrast)
  }, [theme, contrast, systemIsDark])
  return preferences ? resolveLocale([preferences.locale]) : fallbackLocale
}
