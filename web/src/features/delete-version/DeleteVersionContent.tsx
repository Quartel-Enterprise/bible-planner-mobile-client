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
 * Why: a dialog route over the Bible version sheet. It stays open until its ViewModel pops it, once the download is
 * deleted or on cancel, so its buttons and Escape only send events; while the deletion runs it says so and takes no
 * other answer, and cancel is sent once, since a second would pop the sheet below. A second confirm before the deleting
 * state arrives is the ViewModel's to ignore, so a deletion that fails before that state is ever seen leaves nothing
 * locked here.
 */
export function DeleteVersionContent({ isDeleting, events }: { isDeleting: boolean; events: DeleteVersionEvents }) {
  const { deleteVersion: strings, loading } = useMessages()
  const isTop = useIsTopScreen()
  const cancelOnce = useOnce()
  const cancel = () => {
    if (isDeleting) return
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
        {isDeleting && (
          <p role="status" className="text-sm text-muted-foreground">
            {loading}
          </p>
        )}
        <AlertDialogFooter>
          <AlertDialogCancel
            disabled={isDeleting}
            onClick={(event) => {
              event.preventDefault()
              cancel()
            }}
          >
            {strings.cancel}
          </AlertDialogCancel>
          <AlertDialogAction
            disabled={isDeleting}
            className="bg-destructive text-white hover:bg-destructive/90"
            onClick={(event) => {
              event.preventDefault()
              if (!isDeleting) events.handleConfirm()
            }}
          >
            {strings.confirm}
          </AlertDialogAction>
        </AlertDialogFooter>
      </AlertDialogContent>
    </AlertDialog>
  )
}
