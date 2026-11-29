import type { ReactNode } from 'react'

import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
} from '@/components/ui/alert-dialog'
import { useOnce } from '@/lib/useOnce'
import { cn } from '@/lib/utils'
import { useIsTopScreen } from '@/navigation/screenVisibility'

interface Props {
  title: string
  description: string
  cancelLabel: string
  confirmLabel: string
  onCancel: () => void
  onConfirm: () => void
  /** What Escape sends; the cancel button's event when the ViewModel doesn't tell them apart. */
  onDismiss?: () => void
  /** Draws the confirm button as a destructive action (a deletion). */
  isDestructive?: boolean
  /** What goes below the description, such as a don't show again checkbox. */
  children?: ReactNode
}

/*
 * Why: the web's take on the other UIs' alert dialog routes (delete notes, the login warning): it stays open until its
 * ViewModel pops it from the shared back stack, so Escape and the buttons only send events, and the actions keep the
 * dialog from closing itself first. Each event pops the back stack once it lands, so only the first one is sent: a
 * second (Escape after the confirm) would pop the screen below too. Closed while a screen pushed over it covers it, as
 * every dialog entry is.
 */
export function RouteAlertDialog({
  title,
  description,
  cancelLabel,
  confirmLabel,
  onCancel,
  onConfirm,
  onDismiss = onCancel,
  isDestructive = false,
  children,
}: Props) {
  const answer = useOnce()
  const isTop = useIsTopScreen()
  return (
    <AlertDialog
      open={isTop}
      onOpenChange={(open) => {
        if (!open) answer(onDismiss)
      }}
    >
      <AlertDialogContent>
        <AlertDialogHeader>
          <AlertDialogTitle>{title}</AlertDialogTitle>
          <AlertDialogDescription>{description}</AlertDialogDescription>
        </AlertDialogHeader>
        {children}
        <AlertDialogFooter>
          <AlertDialogCancel
            onClick={(event) => {
              event.preventDefault()
              answer(onCancel)
            }}
          >
            {cancelLabel}
          </AlertDialogCancel>
          <AlertDialogAction
            className={cn(isDestructive && 'bg-destructive text-white hover:bg-destructive/90')}
            onClick={(event) => {
              event.preventDefault()
              answer(onConfirm)
            }}
          >
            {confirmLabel}
          </AlertDialogAction>
        </AlertDialogFooter>
      </AlertDialogContent>
    </AlertDialog>
  )
}
