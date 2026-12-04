import { AccountAlertDialog } from '@/features/account/AccountAlertDialog'
import { ErrorNotice } from '@/features/account/ErrorNotice'
import { useMessages } from '@/i18n/I18nProvider'
import type { LogoutEvents, LogoutState } from './model'

interface Props {
  state: LogoutState | null
  /** How many sign outs failed, each shown and letting the dialog answer again. */
  errorCount: number
  events: LogoutEvents
}

/*
 * Why: the sign out confirmation. It asks first, shows the sync and the session's end while the ViewModel signs out,
 * and asks again when that fails: to sign out anyway when the pending changes couldn't sync, or the same question after
 * another error, which it shows.
 */
export function LogoutContent({ state, errorCount, events }: Props) {
  const { account: strings } = useMessages()
  if (!state) return null
  const isPendingChangesError = state.status === 'pending_changes_error'
  const progress =
    state.status === 'loading'
      ? { text: state.phase === 'syncing' ? strings.logout.syncing : strings.logout.endingSession, isDone: false }
      : null
  return (
    <AccountAlertDialog
      title={isPendingChangesError ? strings.logout.pendingChangesTitle : strings.logout.title}
      description={isPendingChangesError ? strings.logout.pendingChangesMessage : strings.logout.message}
      progress={progress}
      cancelLabel={strings.logout.cancel}
      confirmLabel={isPendingChangesError ? strings.logout.signOutAnyway : strings.logout.confirm}
      isDestructive={isPendingChangesError}
      answerKey={`${state.status}:${String(errorCount)}`}
      onCancel={() => {
        events.handleCancel()
      }}
      onDismiss={() => {
        events.handleDismiss()
      }}
      onConfirm={() => {
        if (isPendingChangesError) events.handleForceLogout()
        else events.handleConfirm()
      }}
    >
      {errorCount > 0 && state.status === 'idle' && <ErrorNotice text={strings.logout.error} />}
    </AccountAlertDialog>
  )
}
