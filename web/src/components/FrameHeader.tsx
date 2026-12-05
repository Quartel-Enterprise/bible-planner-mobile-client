import type { ReactNode } from 'react'

import { useHeaderHeightVariable } from '@/lib/useHeaderHeightVariable'

/**
 * The bar over a screen drawn inside the app's frame, which sticks to the top as the screen scrolls: it holds the
 * screen's breadcrumb, where the screens outside the frame have a back button and their title.
 */
export function FrameHeader({ children }: { children: ReactNode }) {
  const headerRef = useHeaderHeightVariable()
  return (
    <header
      ref={headerRef}
      className="sticky top-0 z-10 flex h-14 items-center gap-3 border-b bg-background/90 px-4 backdrop-blur md:px-6"
    >
      {children}
    </header>
  )
}
