import { DeleteAccountPresenter, type JsDeleteAccountState } from 'bibleplanner-shared'

import { usePresenter, useWatch } from '@/bridge/usePresenter'
import { useOutcome } from '@/features/account/useOutcome'
import { useMessages } from '@/i18n/I18nProvider'
import { DeleteAccountContent } from './DeleteAccountContent'

/** The delete account dialog over the shared DeleteAccountViewModel, through its presenter. */
export function DeleteAccountDialog() {
  const { account: strings } = useMessages()
  const presenter = usePresenter(() => new DeleteAccountPresenter())
  const state = useWatch(presenter, (p, onChange: (state: JsDeleteAccountState) => void) => p.observeState(onChange))
  const errorCount = useOutcome(presenter, strings.deleteAccount.success)
  if (!presenter) return null
  return <DeleteAccountContent state={state} errorCount={errorCount} events={presenter} />
}
