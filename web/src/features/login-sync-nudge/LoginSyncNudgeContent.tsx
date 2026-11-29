import { useId } from 'react'

import { RouteAlertDialog } from '@/components/RouteAlertDialog'
import { Checkbox } from '@/components/ui/checkbox'
import { useMessages } from '@/i18n/I18nProvider'

/** The events the alert sends: LoginSyncNudgePresenter's handle methods, or a test's fake. */
export interface LoginSyncNudgeEvents {
  handleDontShowAgainToggle(isChecked: boolean): void
  handleLogin(): void
  handleNotNow(): void
  handleDismiss(): void
}

/*
 * Why: the alert that offers to log in after a change saved only on this device, a dialog route. The ViewModel snoozes
 * the nudge on Not now and Escape alike, or turns it off for good with the checkbox ticked, as it closes it.
 */
export function LoginSyncNudgeContent({
  isDontShowAgainChecked,
  events,
}: {
  isDontShowAgainChecked: boolean
  events: LoginSyncNudgeEvents
}) {
  const { loginSyncNudge: strings } = useMessages()
  const checkboxId = useId()
  return (
    <RouteAlertDialog
      title={strings.title}
      description={strings.message}
      cancelLabel={strings.notNow}
      confirmLabel={strings.login}
      onCancel={() => {
        events.handleNotNow()
      }}
      onConfirm={() => {
        events.handleLogin()
      }}
      onDismiss={() => {
        events.handleDismiss()
      }}
    >
      <div className="flex items-center gap-2">
        <Checkbox
          id={checkboxId}
          checked={isDontShowAgainChecked}
          onCheckedChange={(checked) => {
            events.handleDontShowAgainToggle(checked === true)
          }}
        />
        <label htmlFor={checkboxId} className="text-sm">
          {strings.dontShowAgain}
        </label>
      </div>
    </RouteAlertDialog>
  )
}
