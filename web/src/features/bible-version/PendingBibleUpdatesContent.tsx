import { RefreshCw } from 'lucide-react'
import { useId } from 'react'

import { LoadingState } from '@/components/LoadingState'
import { SheetDialog } from '@/components/SheetDialog'
import { Button } from '@/components/ui/button'
import { Checkbox } from '@/components/ui/checkbox'
import { useMessages } from '@/i18n/I18nProvider'
import { useOnceFlag } from '@/lib/useOnce'
import { megabytesText } from './format'
import { VersionAbbreviation } from './VersionAbbreviation'

/** A new revision of a downloaded version: JsPendingBibleUpdate, or a test's plain object. */
export interface PendingBibleUpdate {
  readonly id: string
  readonly name: string
  readonly sizeInBytes: number | null | undefined
  readonly isSelected: boolean
}

/** The events the prompt sends: PendingBibleUpdatesPresenter's handle methods, or a test's fake. */
export interface PendingBibleUpdatesEvents {
  handleToggle(versionId: string): void
  handleUpdate(): void
  handleDismiss(): void
}

function UpdateRow({ update, onToggle }: { update: PendingBibleUpdate; onToggle: () => void }) {
  const strings = useMessages()
  const id = useId()
  return (
    <label htmlFor={id} className="flex cursor-pointer items-center gap-3 px-3 py-2">
      <Checkbox id={id} checked={update.isSelected} onCheckedChange={onToggle} />
      <VersionAbbreviation versionId={update.id} isSelected={false} />
      <span className="flex min-w-0 flex-col gap-0.5">
        <span className="font-semibold">{update.name}</span>
        {update.sizeInBytes != null && (
          <span className="text-xs text-muted-foreground">{megabytesText(update.sizeInBytes, strings.bibleVersion)}</span>
        )}
      </span>
    </label>
  )
}

/*
 * Why: the prompt offering the new revisions of downloaded versions, each checked unless the user unchecks it. Its
 * ViewModel pops it once it updated or was dismissed, so the first of the two is the only one sent: a second would pop
 * the screen below.
 */
export function PendingBibleUpdatesContent({
  updates,
  events,
}: {
  /** null until the updates load. */
  updates: readonly PendingBibleUpdate[] | null
  events: PendingBibleUpdatesEvents
}) {
  const { pendingBibleUpdates: strings } = useMessages()
  const [isClosing, close] = useOnceFlag()
  const selectedCount = updates?.filter((update) => update.isSelected).length ?? 0
  const title = (updates?.length ?? 0) > 1 ? strings.updatesAvailable : strings.updateAvailable
  return (
    <SheetDialog
      title={title}
      doneLabel={strings.cancel}
      onDismiss={() => {
        close(() => {
          events.handleDismiss()
        })
      }}
    >
      <p className="text-sm text-muted-foreground">{strings.description}</p>
      {updates ? (
        <div className="divide-y rounded-xl border">
          {updates.map((update) => (
            <UpdateRow
              key={update.id}
              update={update}
              onToggle={() => {
                events.handleToggle(update.id)
              }}
            />
          ))}
        </div>
      ) : (
        <LoadingState />
      )}
      <Button
        size="lg"
        disabled={selectedCount === 0 || isClosing}
        onClick={() => {
          close(() => {
            events.handleUpdate()
          })
        }}
      >
        <RefreshCw aria-hidden />
        {selectedCount > 1 ? strings.updateCount(selectedCount) : strings.update}
      </Button>
    </SheetDialog>
  )
}
