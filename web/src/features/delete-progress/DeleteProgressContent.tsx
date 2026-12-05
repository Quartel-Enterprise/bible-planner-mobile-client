import { ListX } from 'lucide-react'

import { AccountAlertDialog } from '@/features/account/AccountAlertDialog'
import { ConsequenceList } from '@/features/account/ConsequenceList'
import { ErrorNotice } from '@/features/account/ErrorNotice'
import { useMessages } from '@/i18n/I18nProvider'

/** The events the dialog sends: DeleteAllProgressPresenter's handle methods, or a test's fake. */
export interface DeleteProgressEvents {
  handleConfirm(): void
  handleCancel(): void
}

interface Props {
  /** "idle", "loading" or "success"; null until the first state. */
  status: string | null
  /** Whether an account is signed in: without one there is no cloud copy and no account to keep. */
  isSignedIn: boolean
  /** How many resets failed, each shown and letting the dialog answer again. */
  errorCount: number
  events: DeleteProgressEvents
}

/*
 * Why: the delete all progress confirmation: what goes and what stays, then the reset's progress and its check until
 * the ViewModel closes the dialog. A failed reset asks again, as the SwiftUI dialog does.
 */
export function DeleteProgressContent({ status, isSignedIn, errorCount, events }: Props) {
  const { account: strings } = useMessages()
  if (status === null) return null
  const progress =
    status === 'idle'
      ? null
      : {
          text: status === 'success' ? strings.deleteProgress.deleted : strings.deleteProgress.deleting,
          isDone: status === 'success',
        }
  return (
    <AccountAlertDialog
      icon={<ListX aria-hidden className="size-6 text-muted-foreground" />}
      title={strings.deleteProgress.title}
      description={isSignedIn ? strings.deleteProgress.message : strings.deleteProgress.messageSignedOut}
      progress={progress}
      cancelLabel={strings.deleteProgress.cancel}
      confirmLabel={strings.deleteProgress.confirm}
      isDestructive
      answerKey={`${status}:${String(errorCount)}`}
      onCancel={() => {
        events.handleCancel()
      }}
      onConfirm={() => {
        events.handleConfirm()
      }}
    >
      <ConsequenceList
        items={[
          { text: strings.deleteProgress.removesChapters, isKept: false },
          { text: strings.deleteProgress.removesPlans, isKept: false },
          {
            text: isSignedIn ? strings.deleteProgress.keepsAccount : strings.deleteProgress.keepsPreferences,
            isKept: true,
          },
        ]}
      />
      {errorCount > 0 && status === 'idle' && <ErrorNotice text={strings.deleteProgress.error} />}
    </AccountAlertDialog>
  )
}
