import { useEffect, useRef } from 'react'

import { HistorySync, type BrowserHistory } from './historySync'
import type { Navigation } from './model'

/**
 * Keeps the browser history in step with the shared back stack (see HistorySync) while the page shows it: stackSize
 * is the stack's latest size, null until the first one arrives.
 */
export function useHistorySync(
  navigation: Navigation | null,
  stackSize: number | null,
  history: BrowserHistory = window.history,
) {
  const syncRef = useRef<HistorySync | null>(null)
  const historyRef = useRef(history)

  useEffect(() => {
    if (!navigation) return
    const sync = new HistorySync(historyRef.current, navigation)
    syncRef.current = sync
    // Why: each screen gets its own scroll position back (NavigationHost), so the browser doesn't restore one too.
    if ('scrollRestoration' in window.history) window.history.scrollRestoration = 'manual'
    const onPopState = (event: PopStateEvent) => {
      sync.onPopState(event.state)
    }
    window.addEventListener('popstate', onPopState)
    return () => {
      window.removeEventListener('popstate', onPopState)
      syncRef.current = null
    }
  }, [navigation])

  useEffect(() => {
    if (stackSize !== null) syncRef.current?.onStackSize(stackSize)
  }, [stackSize, navigation])
}
