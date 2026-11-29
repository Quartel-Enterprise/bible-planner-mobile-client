import { LoginSyncNudgePresenter } from 'bibleplanner-shared'

import { usePresenter, useWatch } from '@/bridge/usePresenter'
import { LoginSyncNudgeContent } from './LoginSyncNudgeContent'

/** The login sync nudge over the shared LoginSyncNudgeViewModel, through its presenter. */
export function LoginSyncNudgeDialog() {
  const presenter = usePresenter(() => new LoginSyncNudgePresenter())
  const isChecked = useWatch(presenter, (p, onChange: (isChecked: boolean) => void) => p.observeDontShowAgain(onChange))
  if (!presenter) return null
  return <LoginSyncNudgeContent isDontShowAgainChecked={isChecked ?? false} events={presenter} />
}
