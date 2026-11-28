import { useCallback, useEffect, useRef, useState } from 'react'

/**
 * A flag that show() turns on for durationMs, such as a "copied" notice. Calling show() again while it is on starts the
 * duration over, and the timer stops when the component goes away.
 */
export function useTransientFlag(durationMs: number): [isOn: boolean, show: () => void] {
  const [isOn, setIsOn] = useState(false)
  const timeout = useRef<number | undefined>(undefined)
  useEffect(
    () => () => {
      window.clearTimeout(timeout.current)
    },
    [],
  )
  const show = useCallback(() => {
    window.clearTimeout(timeout.current)
    setIsOn(true)
    timeout.current = window.setTimeout(() => {
      setIsOn(false)
    }, durationMs)
  }, [durationMs])
  return [isOn, show]
}
