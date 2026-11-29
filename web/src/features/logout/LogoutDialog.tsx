import { LogoutPresenter, type JsLogoutState } from 'bibleplanner-shared'

import { usePresenter, useWatch } from '@/bridge/usePresenter'
import { useOutcome } from '@/features/account/useOutcome'
import { useMessages } from '@/i18n/I18nProvider'
import { LogoutContent } from './LogoutContent'

/** The sign out confirmation over the shared LogoutViewModel, through its presenter. */
export function LogoutDialog() {
  const { account: strings } = useMessages()
  const presenter = usePresenter(() => new LogoutPresenter())
  const state = useWatch(presenter, (p, onChange: (state: JsLogoutState) => void) => p.observeState(onChange))
  const errorCount = useOutcome(presenter, strings.logout.success)
  if (!presenter) return null
  return <LogoutContent state={state} errorCount={errorCount} events={presenter} />
}
