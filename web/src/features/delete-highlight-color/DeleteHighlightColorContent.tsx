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

/** The events the dialog sends: DeleteHighlightColorPresenter's handle methods, or a test's fake. */
export interface DeleteHighlightColorEvents {
  handleConfirm(shouldKeepHighlights: boolean): void
  handleCancel(): void
}

/*
 * Why: a dialog route over the verse selection panel. It stays open until its ViewModel pops it from the shared back
 * stack, after the color is removed or on cancel, so Escape and its three buttons only send events, the first of them
 * once: each pops the back stack when it lands, so a second one would pop the panel too.
 */
export function DeleteHighlightColorContent({ events }: { events: DeleteHighlightColorEvents }) {
  const strings = useMessages().deleteHighlightColor
  const answer = useOnce()
  const isTop = useIsTopScreen()
  const cancel = () => {
    answer(() => {
      events.handleCancel()
    })
  }
  const confirm = (shouldKeepHighlights: boolean) => {
    answer(() => {
      events.handleConfirm(shouldKeepHighlights)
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
        <AlertDialogFooter>
          <AlertDialogCancel
            onClick={(event) => {
              event.preventDefault()
              cancel()
            }}
          >
            {strings.cancel}
          </AlertDialogCancel>
          <AlertDialogAction
            className="bg-destructive text-white hover:bg-destructive/90"
            onClick={(event) => {
              event.preventDefault()
              confirm(false)
            }}
          >
            {strings.deleteAll}
          </AlertDialogAction>
          <AlertDialogAction
            onClick={(event) => {
              event.preventDefault()
              confirm(true)
            }}
          >
            {strings.keepHighlights}
          </AlertDialogAction>
        </AlertDialogFooter>
      </AlertDialogContent>
    </AlertDialog>
  )
}
