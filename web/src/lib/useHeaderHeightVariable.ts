import { useEffect, useRef } from 'react'

import { useIsTopScreen } from '@/navigation/screenVisibility'
import { mirrorElementSize } from './useElementSizeVariable'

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
    // Why: the variable is left as it is on cleanup, since by then the screen that covers this one has set its own.
    return mirrorElementSize(header, '--header-height')
  }, [isTop])
  return headerRef
}
