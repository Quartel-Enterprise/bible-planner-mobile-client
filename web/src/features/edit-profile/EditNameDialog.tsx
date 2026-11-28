import { EditNamePresenter, type JsEditNameState } from 'bibleplanner-shared'

import { useRootSnackbar } from '@/components/RootSnackbar'
import { useAction, usePresenter, useWatch } from '@/bridge/usePresenter'
import { useMessages } from '@/i18n/I18nProvider'
import { EditNameContent } from './EditNameContent'

/*
 * Why: the name dialog over the shared EditNameViewModel, through its presenter. The ViewModel says the name was
 * updated as the dialog closes, so the message shows on the app's snackbar.
 */
export function EditNameDialog() {
  const { account: strings } = useMessages()
  const showMessage = useRootSnackbar()
  const presenter = usePresenter(() => new EditNamePresenter())
  const state = useWatch(presenter, (p, onChange: (state: JsEditNameState) => void) => p.observeState(onChange))
  useAction(
    presenter,
    (p, onUpdated) => p.observeNameUpdated(onUpdated),
    () => {
      showMessage(strings.editName.updated)
    },
  )
  if (!presenter) return null
  return <EditNameContent state={state} events={presenter} />
}
