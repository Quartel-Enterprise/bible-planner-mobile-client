import { RenameDevicePresenter, type JsRenameDeviceRoute } from 'bibleplanner-shared'

import { useRootSnackbar } from '@/components/RootSnackbar'
import { useAction, usePresenter } from '@/bridge/usePresenter'
import { useMessages } from '@/i18n/I18nProvider'
import { RenameDeviceContent } from './RenameDeviceContent'

/*
 * Why: the rename device dialog over the shared RenameDeviceViewModel, through its presenter. A failed rename is
 * reported as the dialog closes, so it shows on the app's snackbar (inside account details, below it).
 */
export function RenameDeviceDialog({ route }: { route: JsRenameDeviceRoute }) {
  const { account: strings } = useMessages()
  const showMessage = useRootSnackbar()
  const presenter = usePresenter(() => new RenameDevicePresenter(route))
  useAction(
    presenter,
    (p, onError) => p.observeError(onError),
    () => {
      showMessage(strings.renameDevice.error)
    },
  )
  if (!presenter) return null
  return <RenameDeviceContent currentName={route.currentName} events={presenter} />
}
