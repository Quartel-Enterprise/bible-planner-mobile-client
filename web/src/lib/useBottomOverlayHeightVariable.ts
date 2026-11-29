import { useEffect, useRef } from 'react'

/*
 * Why: an overlay fixed over the page's bottom (the verse selection panel) would hide the reader's last lines and the
 * snackbar, so while it is mounted it sets --bottom-overlay-height to its height, which the reader pads its end with and
 * the snackbar stands on, as Compose's ReserveBottomOverlayHeightEffect does. It is removed with the overlay.
 */
export function useBottomOverlayHeightVariable<T extends HTMLElement>() {
  const overlayRef = useRef<T>(null)
  useEffect(() => {
    const overlay = overlayRef.current
    if (!overlay) return
    const root = document.documentElement
    const update = () => {
      root.style.setProperty('--bottom-overlay-height', `${String(overlay.offsetHeight)}px`)
    }
    update()
    const observer = typeof ResizeObserver === 'undefined' ? null : new ResizeObserver(update)
    observer?.observe(overlay)
    return () => {
      observer?.disconnect()
      root.style.removeProperty('--bottom-overlay-height')
    }
  }, [])
  return overlayRef
}
