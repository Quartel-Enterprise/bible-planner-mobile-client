import { TextPromptDialog } from '@/features/account/TextPromptDialog'
import { useMessages } from '@/i18n/I18nProvider'
import type { RenameDeviceEvents } from './model'

/** The rename device dialog: the device's name in a field, saved or left as it was. */
export function RenameDeviceContent({ currentName, events }: { currentName: string; events: RenameDeviceEvents }) {
  const { account: strings } = useMessages()
  return (
    <TextPromptDialog
      title={strings.renameDevice.title}
      label={strings.renameDevice.label}
      initialValue={currentName}
      saveLabel={strings.renameDevice.save}
      cancelLabel={strings.renameDevice.cancel}
      onSave={(name) => {
        events.handleConfirm(name)
      }}
      onCancel={() => {
        events.handleDismiss()
      }}
    />
  )
}
