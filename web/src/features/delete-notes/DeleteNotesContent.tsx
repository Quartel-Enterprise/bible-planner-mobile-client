import { useRef } from 'react'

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
import { useMessages } from '@/i18n/I18nProvider'

/** The events the dialog sends: DeleteNotesPresenter's handle methods, or a test's fake. */
export interface DeleteNotesEvents {
  handleConfirm(): void
  handleCancel(): void
}

/*
 * Why: a dialog route over the day. It stays open until its ViewModel pops it from the shared back stack, after the
 * notes are deleted or on cancel, so Escape, Cancel and Delete only send events; the actions keep the dialog from
 * closing itself first.
 */
export function DeleteNotesContent({ events }: { events: DeleteNotesEvents }) {
  const { deleteNotes: strings } = useMessages()
  // Why: each event pops the back stack once it lands, so a second one (Escape after Delete) would pop the day too.
  const hasAnswered = useRef(false)
  const answer = (send: () => void) => {
    if (hasAnswered.current) return
    hasAnswered.current = true
    send()
  }
  return (
    <AlertDialog
      open
      onOpenChange={(open) => {
        if (!open) {
          answer(() => {
            events.handleCancel()
          })
        }
      }}
    >
      <AlertDialogContent>
        <AlertDialogHeader>
          <AlertDialogTitle>{strings.title}</AlertDialogTitle>
          <AlertDialogDescription>{strings.message}</AlertDialogDescription>
        </AlertDialogHeader>
        <AlertDialogFooter>
          <AlertDialogCancel
            onClick={(event) => {
              event.preventDefault()
              answer(() => {
                events.handleCancel()
              })
            }}
          >
            {strings.cancel}
          </AlertDialogCancel>
          <AlertDialogAction
            className="bg-destructive text-white hover:bg-destructive/90"
            onClick={(event) => {
              event.preventDefault()
              answer(() => {
                events.handleConfirm()
              })
            }}
          >
            {strings.confirm}
          </AlertDialogAction>
        </AlertDialogFooter>
      </AlertDialogContent>
    </AlertDialog>
  )
}
