import { useCallback, useSyncExternalStore } from 'react'

/**
 * Whether the window matches a media query ("(min-width: 840px)"), following it as the window resizes. False where
 * matchMedia is missing (jsdom), so a screen draws its narrow layout there.
 */
export function useMediaQuery(query: string): boolean {
  const subscribe = useCallback(
    (onChange: () => void) => {
      if (typeof window.matchMedia !== 'function') return () => undefined
      const list = window.matchMedia(query)
      list.addEventListener('change', onChange)
      return () => {
        list.removeEventListener('change', onChange)
      }
    },
    [query],
  )
  return useSyncExternalStore(subscribe, () => typeof window.matchMedia === 'function' && window.matchMedia(query).matches)
}
