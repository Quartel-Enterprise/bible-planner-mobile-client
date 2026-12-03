import { useEffect, useRef } from 'react'

/*
 * Why: an overlay fixed over the page's bottom (the verse selection panel) would hide the reader's last lines and the
 * snackbar, so while it is mounted it sets --bottom-overlay-height to its height, which the reader pads its end with and
 * the snackbar stands on, as Compose's ReserveBottomOverlayHeightEffect does. It is removed with the overlay. The main
 * screen's bottom navigation sets its own variable (--bottom-bar-height), so it never overwrites the panel's.
 */
export function useBottomOverlayHeightVariable<T extends HTMLElement>(variable = '--bottom-overlay-height') {
  const overlayRef = useRef<T>(null)
  useEffect(() => {
    const overlay = overlayRef.current
    if (!overlay) return
    const root = document.documentElement
    const update = () => {
      root.style.setProperty(variable, `${String(overlay.offsetHeight)}px`)
    }
    update()
    const observer = typeof ResizeObserver === 'undefined' ? null : new ResizeObserver(update)
    observer?.observe(overlay)
    return () => {
      observer?.disconnect()
      root.style.removeProperty(variable)
    }
  }, [variable])
  return overlayRef
}
