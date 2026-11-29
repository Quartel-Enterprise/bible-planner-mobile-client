import { AlertDialogRoute } from '@/components/AlertDialogRoute'
import { useMessages } from '@/i18n/I18nProvider'

/** The events the dialog sends: DeleteNotesPresenter's handle methods, or a test's fake. */
export interface DeleteNotesEvents {
  handleConfirm(): void
  handleCancel(): void
}

/** The day's notes removal, a dialog route over the day, popped by its ViewModel once the notes are gone or on cancel. */
export function DeleteNotesContent({ events }: { events: DeleteNotesEvents }) {
  const { deleteNotes: strings } = useMessages()
  return (
    <AlertDialogRoute
      title={strings.title}
      message={strings.message}
      cancelLabel={strings.cancel}
      onCancel={() => {
        events.handleCancel()
      }}
      actions={[
        {
          label: strings.confirm,
          isDestructive: true,
          onClick: () => {
            events.handleConfirm()
          },
        },
      ]}
    />
  )
}
