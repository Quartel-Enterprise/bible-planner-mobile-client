import { useEffect, useRef } from 'react'

import { useIsTopScreen } from '@/navigation/screenVisibility'

/*
 * Why: a header wraps to two rows on a narrow screen, so what scrolls under it (a week the plan jumps to, the sticky
 * overview) reads its real height from --header-height instead of assuming one row. Every screen of the back stack
 * stays mounted, so only the top screen's header sets it, and sets it again when its screen comes back on top. A header
 * its own screen hides (the main screen's, on a phone and on the desktop) measures 0, so nothing leaves room for it.
 */
export function useHeaderHeightVariable() {
  const headerRef = useRef<HTMLElement>(null)
  const isTop = useIsTopScreen()
  useEffect(() => {
    const header = headerRef.current
    if (!header || !isTop) return
    const update = () => {
      document.documentElement.style.setProperty('--header-height', `${String(header.offsetHeight)}px`)
    }
    update()
    if (typeof ResizeObserver === 'undefined') return
    const observer = new ResizeObserver(update)
    observer.observe(header)
    return () => {
      observer.disconnect()
    }
  }, [isTop])
  return headerRef
}
