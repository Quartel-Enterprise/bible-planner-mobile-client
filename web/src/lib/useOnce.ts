import { useCallback, useRef, useState } from 'react'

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

/**
 * useOnce, also telling whether its action ran, so a dialog can disable the buttons that would close it again while its
 * ViewModel works before popping it.
 */
export function useOnceFlag(): [hasRun: boolean, run: (action: () => void) => void] {
  const once = useOnce()
  const [hasRun, setHasRun] = useState(false)
  const run = useCallback(
    (action: () => void) => {
      once(() => {
        setHasRun(true)
        action()
      })
    },
    [once],
  )
  return [hasRun, run]
}
