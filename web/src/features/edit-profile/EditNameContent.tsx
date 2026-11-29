import { TextPromptDialog } from '@/features/account/TextPromptDialog'
import { useMessages } from '@/i18n/I18nProvider'
import type { EditNameEvents, EditNameState } from './model'

/** The longest name the field takes, as the other UIs' name dialog. */
const MAX_DISPLAY_NAME_LENGTH = 50

/*
 * Why: the name dialog, drawn once the current name loads so the field starts from it, as the shared dialog does.
 */
export function EditNameContent({ state, events }: { state: EditNameState | null; events: EditNameEvents }) {
  const { account: strings } = useMessages()
  if (!state || state.isLoading) return null
  return (
    <TextPromptDialog
      title={strings.editName.title}
      description={strings.editName.subtitle}
      label={strings.editName.placeholder}
      initialValue={state.currentName ?? ''}
      maxLength={MAX_DISPLAY_NAME_LENGTH}
      saveLabel={strings.editName.save}
      cancelLabel={strings.editName.cancel}
      onSave={(name) => {
        events.handleSave(name)
      }}
      onCancel={() => {
        events.handleDismiss()
      }}
    />
  )
}
