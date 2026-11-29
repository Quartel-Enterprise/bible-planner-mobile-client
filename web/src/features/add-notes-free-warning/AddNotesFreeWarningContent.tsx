import { RouteAlertDialog } from '@/components/RouteAlertDialog'
import { useMessages } from '@/i18n/I18nProvider'

/** What the warning shows and sends: AddNotesFreeWarningPresenter, or a test's fake. */
export interface AddNotesFreeWarning {
  readonly maxFreeNotesAmount: number
  /** "day" or "verse": which notes the limit counts. */
  readonly type: string
  handleSubscribeClick(): void
  handleCancel(): void
}

/**
 * The dialog route a free user gets on reaching the notes limit, popped by its ViewModel on cancel or replaced by the
 * paywall.
 */
export function AddNotesFreeWarningContent({ warning }: { warning: AddNotesFreeWarning }) {
  const strings = useMessages().addNotesFreeWarning
  const message =
    warning.type === 'verse'
      ? strings.verseMessage(warning.maxFreeNotesAmount)
      : strings.dayMessage(warning.maxFreeNotesAmount)
  return (
    <RouteAlertDialog
      title={strings.title}
      description={message}
      cancelLabel={strings.cancel}
      confirmLabel={strings.seePlans}
      onCancel={() => {
        warning.handleCancel()
      }}
      onConfirm={() => {
        warning.handleSubscribeClick()
      }}
    />
  )
}
