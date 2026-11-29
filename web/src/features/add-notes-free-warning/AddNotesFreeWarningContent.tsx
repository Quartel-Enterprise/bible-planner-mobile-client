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

/** What the warning shows and sends: AddNotesFreeWarningPresenter, or a test's fake. */
export interface AddNotesFreeWarning {
  readonly maxFreeNotesAmount: number
  /** "day" or "verse": which notes the limit counts. */
  readonly type: string
  handleSubscribeClick(): void
  handleCancel(): void
}

/*
 * Why: a dialog route a free user gets on reaching the notes limit. It stays open until its ViewModel pops it, or puts
 * the paywall in its place, so Escape and its buttons only send events, the first of them once: a second one would pop
 * the screen below too.
 */
export function AddNotesFreeWarningContent({ warning }: { warning: AddNotesFreeWarning }) {
  const strings = useMessages().addNotesFreeWarning
  const answer = useOnce()
  const isTop = useIsTopScreen()
  const cancel = () => {
    answer(() => {
      warning.handleCancel()
    })
  }
  const message =
    warning.type === 'verse'
      ? strings.verseMessage(warning.maxFreeNotesAmount)
      : strings.dayMessage(warning.maxFreeNotesAmount)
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
          <AlertDialogDescription>{message}</AlertDialogDescription>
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
            onClick={(event) => {
              event.preventDefault()
              answer(() => {
                warning.handleSubscribeClick()
              })
            }}
          >
            {strings.seePlans}
          </AlertDialogAction>
        </AlertDialogFooter>
      </AlertDialogContent>
    </AlertDialog>
  )
}
