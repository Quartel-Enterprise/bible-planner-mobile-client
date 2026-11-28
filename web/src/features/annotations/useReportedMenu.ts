import { useRef } from 'react'

import { useScreenOverlay } from '@/navigation/screenVisibility'

/**
 * A screen owned menu whose opening and dismissal the ViewModel tracks, as Android reports its dropdowns. Picking an
 * option through pick closes the menu in the ViewModel already, so the close that follows isn't reported as a
 * dismissal; a screen pushed over it closes it like a dismissal.
 */
export function useReportedMenu(
  onOpen: () => void,
  onDismiss: () => void,
): { open: boolean; onOpenChange: (isOpen: boolean) => void; pick: (action: () => void) => void } {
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
    pick: (action) => {
      hasPicked.current = true
      action()
    },
  }
}
