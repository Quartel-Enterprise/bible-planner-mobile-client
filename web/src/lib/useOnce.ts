import { useCallback, useRef } from 'react'

/**
 * Returns a runner that runs only the first action it gets for the life of the component. A screen or dialog that
 * pops the shared back stack stays until the stack's new state renders, so a second click or Escape meanwhile would
 * pop the entry below it too.
 */
export function useOnce(): (action: () => void) => void {
  const hasRun = useRef(false)
  return useCallback((action: () => void) => {
    if (hasRun.current) return
    hasRun.current = true
    action()
  }, [])
}
