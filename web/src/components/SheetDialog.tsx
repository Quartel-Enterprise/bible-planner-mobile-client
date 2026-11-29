import type { ReactNode } from 'react'

import { Button } from '@/components/ui/button'
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { cn } from '@/lib/utils'
import { useIsTopScreen } from '@/navigation/screenVisibility'

interface Props {
  title: string
  doneLabel: string
  /** Asks the ViewModel to close the sheet; Done, Escape and a click outside all send it. */
  onDismiss: () => void
  /** Classes for the dialog's box, such as a wider maximum width. */
  className?: string
  children: ReactNode
}

/*
 * Why: the web's take on the other UIs' sheets (the theme, the app language, contact support): a dialog with its title
 * and a Done button, like the SwiftUI sheets. It stays open until its ViewModel pops the route from the shared back
 * stack, so closing it only sends the dismiss event, and the content scrolls when it is taller than the window.
 */
export function SheetDialog({ title, doneLabel, onDismiss, className, children }: Props) {
  // Why: a screen the sheet opened (its login warning) covers it; it closes meanwhile and comes back as it was left.
  const isTop = useIsTopScreen()
  return (
    <Dialog
      open={isTop}
      onOpenChange={(open) => {
        if (!open) onDismiss()
      }}
    >
      {/*
       * Why: centered with margins instead of the dialog's translate, which would make it the box a fixed descendant
       * (the study suggestion's snackbar) is placed in, so that one stays at the window's bottom instead of scrolling.
       */}
      <DialogContent
        aria-describedby={undefined}
        className={cn('inset-0 m-auto h-fit max-h-[85svh] translate-none gap-0 overflow-y-auto p-0', className)}
      >
        <DialogHeader className="sticky top-0 z-10 flex-row items-center justify-between gap-2 border-b bg-background px-6 py-3 text-left">
          <DialogTitle>{title}</DialogTitle>
          <Button variant="ghost" className="text-primary hover:text-primary" onClick={onDismiss}>
            {doneLabel}
          </Button>
        </DialogHeader>
        <div className="flex flex-col gap-6 p-6">{children}</div>
      </DialogContent>
    </Dialog>
  )
}
