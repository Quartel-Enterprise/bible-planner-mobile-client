import { AccountDetailsPresenter, type JsAccountDetailsState } from 'bibleplanner-shared'

import { useRootSnackbar } from '@/components/RootSnackbar'
import { useAction, usePresenter, useWatch } from '@/bridge/usePresenter'
import { useMessages } from '@/i18n/I18nProvider'
import { AccountDetailsContent } from './AccountDetailsContent'
import { accountDetailsMessageText } from './format'

/** The account details sheet over the shared AccountDetailsViewModel, through its presenter. */
export function AccountDetailsDialog() {
  const { account: strings } = useMessages()
  const showMessage = useRootSnackbar()
  const presenter = usePresenter(() => new AccountDetailsPresenter())
  const state = useWatch(presenter, (p, onChange: (state: JsAccountDetailsState) => void) => p.observeState(onChange))
  useAction<AccountDetailsPresenter, string>(
    presenter,
    (p, onMessage) => p.observeMessage(onMessage),
    (key) => {
      const text = accountDetailsMessageText(key, strings)
      if (text !== null) showMessage(text)
    },
  )
  if (!presenter) return null
  return <AccountDetailsContent state={state} events={presenter} />
}
