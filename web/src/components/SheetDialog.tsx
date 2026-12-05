import type { ReactNode } from 'react'

import { RouteDialog } from '@/components/RouteDialog'
import { Button } from '@/components/ui/button'
import { DialogContent, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { cn } from '@/lib/utils'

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
 * over the content and an outlined Done button under it, as the v2 design system draws shadcn/ui's dialogs. It stays
 * open until its ViewModel pops the route from the shared back stack, so closing it only sends the dismiss event. The
 * content scrolls when it is taller than the window, with the title and Done kept in view.
 */
export function SheetDialog({ title, doneLabel, onDismiss, className, children }: Props) {
  return (
    <RouteDialog onDismiss={onDismiss}>
      {/*
       * Why: centered with margins instead of the dialog's translate, which would make it the box a fixed descendant
       * (the study suggestion's snackbar) is placed in, so that one stays at the window's bottom instead of scrolling.
       */}
      <DialogContent
        aria-describedby={undefined}
        className={cn('inset-0 m-auto h-fit max-h-[85svh] translate-none gap-0 overflow-y-auto p-0', className)}
      >
        <DialogHeader className="sticky top-0 z-10 bg-background px-6 pt-6 pb-3 text-left">
          <DialogTitle>{title}</DialogTitle>
        </DialogHeader>
        <div className="flex flex-col gap-6 px-6 pt-1 pb-2">{children}</div>
        <DialogFooter className="sticky bottom-0 z-10 bg-background px-6 pt-3 pb-6">
          <Button variant="outline" onClick={onDismiss}>
            {doneLabel}
          </Button>
        </DialogFooter>
      </DialogContent>
    </RouteDialog>
  )
}
