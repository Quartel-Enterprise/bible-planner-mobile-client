import { useState } from 'react'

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
import { useOnce } from '@/lib/useOnce'
import { useIsTopScreen } from '@/navigation/screenVisibility'

/** The events the dialog sends: DeleteVersionPresenter's handle methods, or a test's fake. */
export interface DeleteVersionEvents {
  handleConfirm(): void
  handleCancel(): void
}

/*
 * Why: confirms only once per attempt. A click waits for the ViewModel's deleting state, and only its end without the
 * route popping (the deletion failed) lets the user try again, so a double click never deletes twice and pops twice.
 */
function useConfirmGuard(isDeleting: boolean): [isBusy: boolean, confirm: (action: () => void) => void] {
  const [isPending, setPending] = useState(false)
  const [wasDeleting, setWasDeleting] = useState(isDeleting)
  if (wasDeleting !== isDeleting) {
    setWasDeleting(isDeleting)
    if (!isDeleting) setPending(false)
  }
  const isBusy = isPending || isDeleting
  const confirm = (action: () => void) => {
    if (isBusy) return
    setPending(true)
    action()
  }
  return [isBusy, confirm]
}

/*
 * Why: a dialog route over the Bible version sheet. It stays open until its ViewModel pops it, once the download is
 * deleted or on cancel, so its buttons and Escape only send events; while the deletion runs it says so and takes no
 * other answer, and cancel is sent once, since a second would pop the sheet below.
 */
export function DeleteVersionContent({ isDeleting, events }: { isDeleting: boolean; events: DeleteVersionEvents }) {
  const { deleteVersion: strings, loading } = useMessages()
  const isTop = useIsTopScreen()
  const cancelOnce = useOnce()
  const [isBusy, confirm] = useConfirmGuard(isDeleting)
  const cancel = () => {
    if (isBusy) return
    cancelOnce(() => {
      events.handleCancel()
    })
  }
  return (
    <AlertDialog
      open={isTop}
      onOpenChange={(open) => {
        if (!open) cancel()
      }}
    >
      <AlertDialogContent>
        <AlertDialogHeader>
          <AlertDialogTitle>{strings.title}</AlertDialogTitle>
          <AlertDialogDescription>{strings.message}</AlertDialogDescription>
        </AlertDialogHeader>
        {isBusy && (
          <p role="status" className="text-sm text-muted-foreground">
            {loading}
          </p>
        )}
        <AlertDialogFooter>
          <AlertDialogCancel
            disabled={isBusy}
            onClick={(event) => {
              event.preventDefault()
              cancel()
            }}
          >
            {strings.cancel}
          </AlertDialogCancel>
          <AlertDialogAction
            disabled={isBusy}
            className="bg-destructive text-white hover:bg-destructive/90"
            onClick={(event) => {
              event.preventDefault()
              confirm(() => {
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
