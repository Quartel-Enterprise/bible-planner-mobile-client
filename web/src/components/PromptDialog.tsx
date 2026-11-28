import type { ReactNode } from 'react'

import { Dialog, DialogContent, DialogDescription, DialogTitle } from '@/components/ui/dialog'
import { useIsTopScreen } from '@/navigation/screenVisibility'

interface Props {
  /** The decorative icon above the title. */
  icon: ReactNode
  title: string
  description: string
  /** Asks the ViewModel to close the dialog; Escape and a click outside send it. */
  onDismiss: () => void
  /** The actions, stacked under the text. */
  children: ReactNode
}

/*
 * Why: the web's take on the other UIs' short centered sheets (the paywall teaser, the purchase's congratulations): an
 * icon, a title, a sentence and stacked actions, with no header since the actions are the way out. Like every sheet it
 * stays open until its ViewModel pops the route, and closes while a screen pushed over it covers it.
 */
export function PromptDialog({ icon, title, description, onDismiss, children }: Props) {
  const isTop = useIsTopScreen()
  return (
    <Dialog
      open={isTop}
      onOpenChange={(open) => {
        if (!open) onDismiss()
      }}
    >
      <DialogContent className="max-h-[85svh] gap-0 overflow-y-auto px-6 py-8 text-center sm:max-w-md">
        <div className="flex flex-col items-center">
          {icon}
          <DialogTitle className="mt-4 text-2xl font-bold">{title}</DialogTitle>
          <DialogDescription className="mt-2 max-w-xs text-sm">{description}</DialogDescription>
        </div>
        <div className="mt-6 flex flex-col gap-2">{children}</div>
      </DialogContent>
    </Dialog>
  )
}
