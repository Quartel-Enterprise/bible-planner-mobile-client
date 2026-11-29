import { AlertDialogRoute } from '@/components/AlertDialogRoute'
import { useMessages } from '@/i18n/I18nProvider'

/** The events the dialog sends: DeleteHighlightColorPresenter's handle methods, or a test's fake. */
export interface DeleteHighlightColorEvents {
  handleConfirm(shouldKeepHighlights: boolean): void
  handleCancel(): void
}

/**
 * The custom color removal, a dialog route over the verse selection panel, popped by its ViewModel once the color is
 * removed (with its highlights or keeping them) or on cancel.
 */
export function DeleteHighlightColorContent({ events }: { events: DeleteHighlightColorEvents }) {
  const strings = useMessages().deleteHighlightColor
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
          label: strings.deleteAll,
          isDestructive: true,
          onClick: () => {
            events.handleConfirm(false)
          },
        },
        {
          label: strings.keepHighlights,
          onClick: () => {
            events.handleConfirm(true)
          },
        },
      ]}
    />
  )
}
