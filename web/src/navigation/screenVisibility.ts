import { createContext, use, useEffect, useRef, useState } from 'react'

/*
 * Why: NavigationHost hides the screens a pushed one covers, but Radix portals dialogs and menus to document.body, out
 * of the hidden entry. An overlay a covered screen owns would stay over the new top screen and trap its focus, so each
 * entry says whether it is the top screen, and its overlays close while it isn't. True outside a host (tests, a lone
 * screen).
 */
export const ScreenVisibilityContext = createContext(true)

/** Whether the screen this is rendered in is the one the back stack shows. */
export function useIsTopScreen(): boolean {
  return use(ScreenVisibilityContext)
}

/**
 * The open state of a screen owned menu: open as the user leaves it, closed (and reported closed through onOpenChange,
 * as a dismissal would be) once another screen covers its own.
 */
export function useScreenOverlay(onOpenChange: (isOpen: boolean) => void): {
  open: boolean
  onOpenChange: (isOpen: boolean) => void
} {
  const isTop = useIsTopScreen()
  const [isOpen, setIsOpen] = useState(false)
  const [wasTop, setWasTop] = useState(isTop)
  const reportedOpen = useRef(false)
  const onOpenChangeRef = useRef(onOpenChange)
  useEffect(() => {
    onOpenChangeRef.current = onOpenChange
  })
  // Why: reset while rendering, so the covered screen never draws its menu open for a frame.
  if (wasTop !== isTop) {
    setWasTop(isTop)
    if (!isTop) setIsOpen(false)
  }
  useEffect(() => {
    if (isTop || !reportedOpen.current) return
    reportedOpen.current = false
    onOpenChangeRef.current(false)
  }, [isTop])
  return {
    open: isOpen && isTop,
    onOpenChange: (next) => {
      setIsOpen(next)
      reportedOpen.current = next
      onOpenChangeRef.current(next)
    },
  }
}

/**
 * Whether a dialog the ViewModel opens over the screen shows: while the ViewModel has it open and the screen is the top
 * one. Radix portals the dialog out of the screen, so a screen pushed over it dismisses it, as leaving the screen does
 * on the other UIs.
 */
export function useDismissWhenCovered(isOpen: boolean, dismiss: () => void): boolean {
  const isTop = useIsTopScreen()
  const dismissRef = useRef(dismiss)
  useEffect(() => {
    dismissRef.current = dismiss
  })
  useEffect(() => {
    if (!isTop && isOpen) dismissRef.current()
  }, [isTop, isOpen])
  return isOpen && isTop
}
