import { useCallback, useMemo, useSyncExternalStore } from 'react'

/**
 * Whether the window matches a media query ("(min-width: 840px)"), following it as the window resizes. False where
 * matchMedia is missing (jsdom), so a screen draws its narrow layout there.
 */
export function useMediaQuery(query: string): boolean {
  // Why: the snapshot is read on every render (each streamed token of the chat), so the query list is built once.
  const list = useMemo(() => (typeof window.matchMedia === 'function' ? window.matchMedia(query) : null), [query])
  const subscribe = useCallback(
    (onChange: () => void) => {
      if (!list) return () => undefined
      list.addEventListener('change', onChange)
      return () => {
        list.removeEventListener('change', onChange)
      }
    },
    [list],
  )
  return useSyncExternalStore(subscribe, () => list?.matches ?? false)
}
