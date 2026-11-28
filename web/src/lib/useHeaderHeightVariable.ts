import { useEffect, useRef } from 'react'

/*
 * Why: a header wraps to two rows on a narrow screen, so what scrolls under it (a week the plan jumps to, the sticky
 * overview) reads its real height from --header-height instead of assuming one row. Every screen of the back stack
 * stays mounted, and a hidden one measures 0, so only the visible header sets it.
 */
export function useHeaderHeightVariable() {
  const headerRef = useRef<HTMLElement>(null)
  useEffect(() => {
    const header = headerRef.current
    if (!header || typeof ResizeObserver === 'undefined') return
    const root = document.documentElement
    const observer = new ResizeObserver(() => {
      if (header.offsetHeight > 0) root.style.setProperty('--header-height', `${String(header.offsetHeight)}px`)
    })
    observer.observe(header)
    return () => {
      observer.disconnect()
    }
  }, [])
  return headerRef
}
