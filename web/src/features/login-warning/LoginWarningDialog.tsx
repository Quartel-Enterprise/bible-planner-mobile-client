import { LoginWarningPresenter, type JsLoginWarningRoute } from 'bibleplanner-shared'

import { usePresenter } from '@/bridge/usePresenter'
import { LoginWarningContent } from './LoginWarningContent'

/** The login warning over the shared LoginWarningViewModel, through its presenter. */
export function LoginWarningDialog({ route }: { route: JsLoginWarningRoute }) {
  const presenter = usePresenter(() => new LoginWarningPresenter(route))
  if (!presenter) return null
  return <LoginWarningContent reason={presenter.reason} events={presenter} />
}
