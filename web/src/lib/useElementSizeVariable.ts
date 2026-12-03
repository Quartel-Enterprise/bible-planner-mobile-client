import { useCallback, type RefCallback } from 'react'

/*
 * Why: what sits fixed or sticky at the page's edge would hide the page and the snackbar, so while an element is
 * mounted it sets a CSS variable on <html> to its size: the verse selection panel's height (--bottom-overlay-height),
 * which the reader pads its end with and the snackbar stands on, as Compose's ReserveBottomOverlayHeightEffect does; the
 * phone's bottom navigation's (--bottom-bar-height), which the snackbar stands on too; and the rail's width
 * (--rail-width), which the snackbar centers beside. Hidden (display: none, as a screen under another one), the element
 * measures 0. A callback ref, so an element that mounts after the component (the navigation once its tabs load) is
 * measured too; the variable is removed with the element.
 */
export function useElementSizeVariable<T extends HTMLElement>(
  variable: string,
  dimension: 'height' | 'width' = 'height',
): RefCallback<T> {
  return useCallback(
    (element: T | null) => {
      if (!element) return
      const root = document.documentElement
      const update = () => {
        const size = dimension === 'height' ? element.offsetHeight : element.offsetWidth
        root.style.setProperty(variable, `${String(size)}px`)
      }
      update()
      const observer = typeof ResizeObserver === 'undefined' ? null : new ResizeObserver(update)
      observer?.observe(element)
      return () => {
        observer?.disconnect()
        root.style.removeProperty(variable)
      }
    },
    [variable, dimension],
  )
}
