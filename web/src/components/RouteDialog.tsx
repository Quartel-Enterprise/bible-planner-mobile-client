import type { ReactNode } from 'react'

import { Dialog } from '@/components/ui/dialog'
import { useIsTopScreen } from '@/navigation/screenVisibility'

interface Props {
  /** Asks the ViewModel to pop the route; Escape and a click outside send it. */
  onDismiss: () => void
  /** The dialog's content. */
  children: ReactNode
}

/*
 * Why: the shell of every dialog route (the sheets, the prompts, the subscription details). It stays open until its
 * ViewModel pops the route from the shared back stack, so closing it only sends the dismiss event, and it closes while
 * a screen pushed over it covers it, coming back as it was left.
 */
export function RouteDialog({ onDismiss, children }: Props) {
  const isTop = useIsTopScreen()
  return (
    <Dialog
      open={isTop}
      onOpenChange={(open) => {
        if (!open) onDismiss()
      }}
    >
      {children}
    </Dialog>
  )
}
