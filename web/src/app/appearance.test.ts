import { act, renderHook } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'

import { applyAppearance, resolveColorScheme, useAppliedPreferences, type AppPreferences } from './appearance'

function prefs(overrides: Partial<AppPreferences> = {}): AppPreferences {
  return { theme: 'system', contrast: 'standard', locale: 'en', ...overrides }
}

describe('resolveColorScheme', () => {
  it('keeps a light or dark theme whatever the system says', () => {
    expect(resolveColorScheme('light', true)).toBe('light')
    expect(resolveColorScheme('dark', false)).toBe('dark')
  })

  it('follows the system for the system theme and an unknown one', () => {
    expect(resolveColorScheme('system', true)).toBe('dark')
    expect(resolveColorScheme('system', false)).toBe('light')
    expect(resolveColorScheme('sepia', true)).toBe('dark')
  })
})

describe('applyAppearance', () => {
  it('sets the scheme and a raised contrast on the element', () => {
    const root = document.createElement('html')

    applyAppearance(root, 'dark', 'high')

    expect(root.dataset.theme).toBe('dark')
    expect(root.dataset.contrast).toBe('high')
  })

  it('removes the contrast for the standard one and an unknown one', () => {
    const root = document.createElement('html')
    applyAppearance(root, 'light', 'medium')

    applyAppearance(root, 'light', 'standard')
    expect(root.dataset.contrast).toBeUndefined()

    applyAppearance(root, 'light', 'extreme')
    expect(root.dataset.contrast).toBeUndefined()
  })
})

describe('useAppliedPreferences', () => {
  afterEach(() => {
    vi.restoreAllMocks()
    delete document.documentElement.dataset.theme
    delete document.documentElement.dataset.contrast
  })

  /** A system dark mode the test can switch, reporting the change to the listeners. */
  function fakeSystemScheme(isDark: boolean) {
    const listeners = new Set<() => void>()
    const query = {
      get matches() {
        return isDark
      },
      addEventListener: (_: string, listener: () => void) => listeners.add(listener),
      removeEventListener: (_: string, listener: () => void) => listeners.delete(listener),
    }
    vi.spyOn(window, 'matchMedia').mockReturnValue(query as unknown as MediaQueryList)
    return {
      setDark(next: boolean) {
        isDark = next
        for (const listener of listeners) listener()
      },
    }
  }

  it('keeps the system scheme and the fallback locale until the preferences load', () => {
    fakeSystemScheme(true)

    const { result } = renderHook(() => useAppliedPreferences(null, 'es'))

    expect(result.current).toBe('es')
    expect(document.documentElement.dataset.theme).toBe('dark')
    expect(document.documentElement.dataset.contrast).toBeUndefined()
  })

  it('applies the stored theme and contrast, and gives the stored language', () => {
    fakeSystemScheme(true)

    const { result } = renderHook(() =>
      useAppliedPreferences(prefs({ theme: 'light', contrast: 'medium', locale: 'pt-BR' }), 'en'),
    )

    expect(result.current).toBe('pt-BR')
    expect(document.documentElement.dataset.theme).toBe('light')
    expect(document.documentElement.dataset.contrast).toBe('medium')
  })

  it('follows the system while the theme does', () => {
    const system = fakeSystemScheme(false)
    renderHook(() => useAppliedPreferences(prefs({ theme: 'system' }), 'en'))
    expect(document.documentElement.dataset.theme).toBe('light')

    act(() => {
      system.setDark(true)
    })

    expect(document.documentElement.dataset.theme).toBe('dark')
  })

  it('falls back to English for a language the web lacks', () => {
    fakeSystemScheme(false)

    const { result } = renderHook(() => useAppliedPreferences(prefs({ locale: 'fr' }), 'es'))

    expect(result.current).toBe('en')
  })
})
