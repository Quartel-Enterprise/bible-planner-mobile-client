import { RouteAlertDialog } from '@/components/RouteAlertDialog'
import { useMessages } from '@/i18n/I18nProvider'
import { loginWarningMessage } from './format'

/** The events the alert sends: LoginWarningPresenter's handle methods, or a test's fake. */
export interface LoginWarningEvents {
  handleLogin(): void
  handleDismiss(): void
}

/*
 * Why: the alert that asks to log in before something that needs an account (a purchase, syncing a preference...),
 * a dialog route over the screen or sheet that opened it. Log in replaces it with the login sheet.
 */
export function LoginWarningContent({ reason, events }: { reason: string; events: LoginWarningEvents }) {
  const { loginWarning: strings } = useMessages()
  return (
    <RouteAlertDialog
      title={strings.title}
      description={loginWarningMessage(reason, strings)}
      cancelLabel={strings.dismiss}
      confirmLabel={strings.login}
      onCancel={() => {
        events.handleDismiss()
      }}
      onConfirm={() => {
        events.handleLogin()
      }}
    />
  )
}
