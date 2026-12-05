import type { LucideIcon } from 'lucide-react'
import type { ReactNode } from 'react'

import { RouteDialog } from '@/components/RouteDialog'
import { DialogContent, DialogDescription, DialogTitle } from '@/components/ui/dialog'

interface Props {
  /** The decorative icon above the title. */
  icon: ReactNode
  title: string
  description: string
  /** Asks the ViewModel to close the dialog; Escape and a click outside send it. */
  onDismiss: () => void
  /** What goes under the text: the actions, stacked, after any content of the dialog's own. */
  children: ReactNode
}

/** A prompt's icon on its muted tile, in the primary color, decorative. */
export function PromptIconTile({ icon: Icon }: { icon: LucideIcon }) {
  return (
    <span aria-hidden className="flex size-12 items-center justify-center rounded-2xl bg-muted text-primary">
      <Icon className="size-[22px]" />
    </span>
  )
}

/*
 * Why: the web's take on the other UIs' short centered sheets (the paywall teaser, the purchase's congratulations, the
 * ways to donate): an icon, a title, a sentence and stacked actions, with no header since the actions are the way out.
 * Like every sheet it stays open until its ViewModel pops the route, and closes while a screen pushed over it covers
 * it.
 */
export function PromptDialog({ icon, title, description, onDismiss, children }: Props) {
  return (
    <RouteDialog onDismiss={onDismiss}>
      <DialogContent className="max-h-[85svh] gap-4 overflow-y-auto p-6 sm:max-w-md">
        <div className="flex flex-col items-center gap-2.5 text-center">
          {icon}
          <DialogTitle className="text-lg leading-7 font-semibold">{title}</DialogTitle>
          <DialogDescription className="text-sm">{description}</DialogDescription>
        </div>
        <div className="flex flex-col gap-2">{children}</div>
      </DialogContent>
    </RouteDialog>
  )
}
