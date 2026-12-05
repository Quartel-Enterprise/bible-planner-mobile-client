import { Info, UserX } from 'lucide-react'
import { useId, useRef, useState } from 'react'

import { Input } from '@/components/ui/input'
import { AccountAlertDialog, type AccountDialogProgress } from '@/features/account/AccountAlertDialog'
import { ConsequenceList } from '@/features/account/ConsequenceList'
import { ErrorNotice } from '@/features/account/ErrorNotice'
import { SkeletonText } from '@/features/profile/ProfileRow'
import { useMessages } from '@/i18n/I18nProvider'
import type { AccountMessages } from '@/i18n/messages'
import { labelOf } from '@/lib/format'
import type { DeleteAccountEvents, DeleteAccountState } from './model'

interface Props {
  state: DeleteAccountState | null
  /** How many deletions failed, each shown and letting the dialog answer again. */
  errorCount: number
  events: DeleteAccountEvents
}

function progressOf(state: DeleteAccountState, strings: AccountMessages): AccountDialogProgress | null {
  if (state.status === 'deleted') return { text: strings.deleteAccount.deleted, isDone: true }
  if (state.status !== 'deleting') return null
  const text = state.phase === 'closing_account' ? strings.deleteAccount.closing : strings.deleteAccount.deletingData
  return { text, isDone: false }
}

/*
 * Why: the delete account dialog: what goes, the subscription to cancel first for a Pro subscriber, and the keyword to
 * type, which the ViewModel checks to enable Delete, its label a loading bar until the keyword arrives. The field keeps
 * what the user types and sends each change, and the dialog shows the deletion's phases until the ViewModel closes it.
 */
export function DeleteAccountContent({ state, errorCount, events }: Props) {
  const { account: strings, loading } = useMessages()
  const [text, setText] = useState(state?.confirmationText ?? '')
  const inputId = useId()
  const inputRef = useRef<HTMLInputElement>(null)
  if (!state) return null
  const keyword = state.confirmationKeyword
  const store = state.subscriptionStore
  return (
    <AccountAlertDialog
      icon={<UserX aria-hidden className="size-6 text-muted-foreground" />}
      title={strings.deleteAccount.title}
      description={strings.deleteAccount.message}
      progress={progressOf(state, strings)}
      cancelLabel={strings.deleteAccount.cancel}
      confirmLabel={strings.deleteAccount.confirm}
      isDestructive
      isConfirmEnabled={state.isConfirmEnabled}
      answerKey={`${state.status}:${String(errorCount)}`}
      initialFocus={inputRef}
      onCancel={() => {
        events.handleCancel()
      }}
      onDismiss={() => {
        events.handleDismiss()
      }}
      onConfirm={() => {
        events.handleConfirm()
      }}
    >
      <ConsequenceList
        items={[
          { text: strings.deleteAccount.removesProgress, isKept: false },
          { text: strings.deleteAccount.removesNotes, isKept: false },
          { text: strings.deleteAccount.removesPreferences, isKept: false },
        ]}
      />
      {store && (
        <p className="flex gap-2.5 rounded-xl bg-muted p-3 text-xs text-muted-foreground">
          <Info aria-hidden className="size-4 shrink-0" />
          {strings.deleteAccount.subscriptionWarning(labelOf(strings.deleteAccount.stores, store))}
        </p>
      )}
      <p className="text-xs text-muted-foreground">{strings.deleteAccount.serversNote}</p>
      <div className="flex flex-col gap-2">
        <label htmlFor={inputId} className="text-sm text-muted-foreground">
          {keyword ? (
            strings.deleteAccount.confirmationLabel(keyword)
          ) : (
            <>
              <span className="sr-only">{loading}</span>
              <SkeletonText className="h-4 w-40" />
            </>
          )}
        </label>
        <Input
          ref={inputRef}
          id={inputId}
          value={text}
          placeholder={keyword ?? undefined}
          autoCapitalize="characters"
          autoComplete="off"
          spellCheck={false}
          onChange={(event) => {
            setText(event.target.value)
            events.handleConfirmationTextChange(event.target.value)
          }}
        />
      </div>
      {errorCount > 0 && state.status === 'idle' && <ErrorNotice text={strings.deleteAccount.error} />}
    </AccountAlertDialog>
  )
}
