import { LoginPresenter, type JsLoginState } from 'bibleplanner-shared'

import { usePresenter, useWatch } from '@/bridge/usePresenter'
import { LoginContent } from './LoginContent'

/*
 * The login sheet over the shared LoginViewModel, through its presenter. On the web a sign-in redirects the page to the
 * provider and back, so no result reaches this page: the other UIs' result snackbar and Google account dialog never
 * show here.
 */
export function LoginDialog() {
  const presenter = usePresenter(() => new LoginPresenter())
  const state = useWatch(presenter, (p, onChange: (state: JsLoginState) => void) => p.observeState(onChange))
  if (!presenter) return null
  return <LoginContent state={state} links={presenter} events={presenter} />
}
