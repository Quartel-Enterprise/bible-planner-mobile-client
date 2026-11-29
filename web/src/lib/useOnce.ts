import { useCallback, useRef } from 'react'

const NOT_RUN = Symbol('not run')

/**
 * Returns a runner that runs only the first action it gets, for the life of the component or until resetKey changes. A
 * screen or dialog that pops the shared back stack stays until the stack's new state renders, so a second click or
 * Escape meanwhile would pop the entry below it too. A new resetKey lets it run again, as when a ViewModel asks again
 * after a failure.
 */
export function useOnce(resetKey?: unknown): (action: () => void) => void {
  const ranKey = useRef<unknown>(NOT_RUN)
  return useCallback(
    (action: () => void) => {
      if (Object.is(ranKey.current, resetKey)) return
      ranKey.current = resetKey
      action()
    },
    [resetKey],
  )
}
