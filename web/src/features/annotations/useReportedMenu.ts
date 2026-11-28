import { useRef } from 'react'

import { useScreenOverlay } from '@/navigation/screenVisibility'

/**
 * A screen owned menu whose opening and dismissal the ViewModel tracks, as Android reports its dropdowns. Picking an
 * option through pick closes the menu in the ViewModel already, so the close that follows isn't reported as a
 * dismissal; a screen pushed over it closes it like a dismissal.
 *
 * Why non-modal: an option can open a dialog (the removal, the custom range) while the menu still plays its exit
 * animation. A modal menu sets pointer-events: none on body, and a dialog mounted over it can restore that value once it
 * closes, leaving the page unclickable (a known Radix issue). Non-modal, only the dialog touches body; a click outside
 * still dismisses the menu.
 */
export function useReportedMenu(
  onOpen: () => void,
  onDismiss: () => void,
): { open: boolean; onOpenChange: (isOpen: boolean) => void; modal: false; pick: (action: () => void) => void } {
  const hasPicked = useRef(false)
  const menu = useScreenOverlay((isOpen) => {
    if (isOpen) {
      hasPicked.current = false
      onOpen()
    } else if (!hasPicked.current) {
      onDismiss()
    }
  })
  return {
    ...menu,
    modal: false,
    pick: (action) => {
      hasPicked.current = true
      action()
    },
  }
}
