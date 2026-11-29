import { RouteAlertDialog } from '@/components/RouteAlertDialog'
import { useMessages } from '@/i18n/I18nProvider'

/** The events the dialog sends: DeleteNotesPresenter's handle methods, or a test's fake. */
export interface DeleteNotesEvents {
  handleConfirm(): void
  handleCancel(): void
}

/*
 * Why: a dialog route over the day. It stays open until its ViewModel pops it from the shared back stack, after the
 * notes are deleted or on cancel.
 */
export function DeleteNotesContent({ events }: { events: DeleteNotesEvents }) {
  const { deleteNotes: strings } = useMessages()
  return (
    <RouteAlertDialog
      title={strings.title}
      description={strings.message}
      cancelLabel={strings.cancel}
      confirmLabel={strings.confirm}
      isDestructive
      onCancel={() => {
        events.handleCancel()
      }}
      onConfirm={() => {
        events.handleConfirm()
      }}
    />
  )
}
