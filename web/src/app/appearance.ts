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

/*
 * Why: the stored preferences load a moment after the page, so the last applied theme and contrast are kept in this
 * browser and the index.html script paints the first frame with them (keep the key and shape in step with it). It is
 * only a convenience: storage may be blocked or empty, and the shared preferences replace it once they load.
 */
export const APPEARANCE_STORAGE_KEY = 'bibleplanner.appearance'

export interface CachedAppearance {
  readonly theme: string
  readonly contrast: string
}

const defaultAppearance: CachedAppearance = { theme: 'system', contrast: 'standard' }

export function readCachedAppearance(): CachedAppearance {
  try {
    const parsed: unknown = JSON.parse(localStorage.getItem(APPEARANCE_STORAGE_KEY) ?? 'null')
    if (typeof parsed !== 'object' || parsed === null) return defaultAppearance
    const { theme, contrast } = parsed as Partial<Record<keyof CachedAppearance, unknown>>
    return {
      theme: typeof theme === 'string' ? theme : defaultAppearance.theme,
      contrast: typeof contrast === 'string' ? contrast : defaultAppearance.contrast,
    }
  } catch {
    return defaultAppearance
  }
}

export function cacheAppearance(appearance: CachedAppearance) {
  try {
    localStorage.setItem(
      APPEARANCE_STORAGE_KEY,
      JSON.stringify({ theme: appearance.theme, contrast: appearance.contrast }),
    )
  } catch {
    // Why: storage blocked (a private window, site data off) only costs the first frame its stored theme.
  }
}

/**
 * Applies the stored preferences to the page (null until they load, when the page keeps the theme and contrast it
 * last applied, and the browser's language) and returns the locale the strings should be in.
 */
export function useAppliedPreferences(preferences: AppPreferences | null, fallbackLocale: Locale): Locale {
  const systemIsDark = useSystemIsDark()
  const [cached] = useState(readCachedAppearance)
  const theme = preferences?.theme ?? cached.theme
  const contrast = preferences?.contrast ?? cached.contrast
  const isLoaded = preferences !== null
  useEffect(() => {
    applyAppearance(document.documentElement, resolveColorScheme(theme, systemIsDark), contrast)
    if (isLoaded) cacheAppearance({ theme, contrast })
  }, [theme, contrast, systemIsDark, isLoaded])
  return preferences ? resolveLocale([preferences.locale]) : fallbackLocale
}
