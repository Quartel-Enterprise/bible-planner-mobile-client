import { Download, Pause, Play, RefreshCw, Trash2 } from 'lucide-react'
import type { ReactNode } from 'react'

import { LoadingState } from '@/components/LoadingState'
import { SheetDialog } from '@/components/SheetDialog'
import { Button } from '@/components/ui/button'
import { Progress } from '@/components/ui/progress'
import { RadioGroup, RadioGroupItem } from '@/components/ui/radio-group'
import { useLocale, useMessages } from '@/i18n/I18nProvider'
import { useOnce } from '@/lib/useOnce'
import { cn } from '@/lib/utils'
import { abbreviation, languageName, statusText } from './format'
import type { BibleVersion, BibleVersionEvents, BibleVersionsState } from './model'

function ActionButton({ label, onClick, children }: { label: string; onClick: () => void; children: ReactNode }) {
  return (
    <Button variant="ghost" size="icon" aria-label={label} title={label} className="text-primary" onClick={onClick}>
      {children}
    </Button>
  )
}

/*
 * Why: the actions follow the download, as on the other UIs: download what isn't on the device, pause or resume what
 * is coming, update or delete what is there. Delete also stops a download, so it shows while one is in progress.
 */
function VersionActions({ version, events }: { version: BibleVersion; events: BibleVersionEvents }) {
  const { bibleVersion: strings } = useMessages()
  const id = version.id
  const deleteButton = (
    <ActionButton
      label={strings.delete}
      onClick={() => {
        events.handleDelete(id)
      }}
    >
      <Trash2 aria-hidden className="text-muted-foreground" />
    </ActionButton>
  )
  switch (version.downloadStatus) {
    case 'not_started':
      return (
        <ActionButton
          label={strings.download}
          onClick={() => {
            events.handleDownload(id)
          }}
        >
          <Download aria-hidden />
        </ActionButton>
      )
    case 'downloaded':
      return version.hasPendingUpdate ? (
        <ActionButton
          label={strings.update}
          onClick={() => {
            events.handleUpdate(id)
          }}
        >
          <RefreshCw aria-hidden />
        </ActionButton>
      ) : (
        deleteButton
      )
    case 'downloading':
      return (
        <>
          {deleteButton}
          <ActionButton
            label={strings.pause}
            onClick={() => {
              events.handlePause(id)
            }}
          >
            <Pause aria-hidden />
          </ActionButton>
        </>
      )
    case 'paused':
      return (
        <>
          {deleteButton}
          <ActionButton
            label={strings.resume}
            onClick={() => {
              events.handleResume(id)
            }}
          >
            <Play aria-hidden />
          </ActionButton>
        </>
      )
    default:
      return null
  }
}

function VersionRow({ version, events }: { version: BibleVersion; events: BibleVersionEvents }) {
  const { bibleVersion: strings } = useMessages()
  const locale = useLocale()
  const isInProgress = version.downloadStatus === 'downloading' || version.downloadStatus === 'paused'
  const isUpdate = version.downloadStatus === 'downloaded' && version.hasPendingUpdate
  return (
    <div className={cn('flex items-center gap-2 px-3 py-2', version.isSelected && 'bg-primary/10')}>
      <label className="flex min-w-0 flex-1 cursor-pointer items-center gap-3">
        <RadioGroupItem value={version.id} />
        <span
          aria-hidden
          className={cn(
            'flex size-9 shrink-0 items-center justify-center rounded-[10px] text-xs font-semibold',
            version.isSelected ? 'bg-primary text-primary-foreground' : 'bg-secondary text-secondary-foreground',
          )}
        >
          {abbreviation(version.id)}
        </span>
        <span className="flex min-w-0 flex-1 flex-col gap-0.5">
          <span className={cn(version.isSelected && 'font-semibold')}>{version.name}</span>
          <span className={cn('text-xs', isUpdate ? 'font-semibold text-primary' : 'text-muted-foreground')}>
            {statusText(version, strings, locale)}
          </span>
          {isInProgress && (
            <Progress
              aria-label={version.name}
              value={version.progress * 100}
              className={cn('mt-1', version.downloadStatus === 'paused' && '[&>*]:bg-muted-foreground')}
            />
          )}
        </span>
      </label>
      <div className="flex shrink-0 items-center">
        <VersionActions version={version} events={events} />
      </div>
    </div>
  )
}

function VersionGroups({ state, events }: { state: BibleVersionsState; events: BibleVersionEvents }) {
  const { bibleVersion: strings, languageNames } = useMessages()
  const selectedId = state.groups.flatMap((group) => group.versions).find((version) => version.isSelected)?.id ?? ''
  return (
    <RadioGroup
      aria-label={strings.title}
      value={selectedId}
      onValueChange={(versionId) => {
        if (versionId !== selectedId) events.handleSelect(versionId)
      }}
      className="gap-4"
    >
      {state.groups.map((group) => (
        <section key={group.language} className="flex flex-col gap-2">
          <h3 className="text-sm font-medium text-muted-foreground">{languageName(group.language, languageNames)}</h3>
          <div className="divide-y overflow-hidden rounded-xl border bg-card text-card-foreground">
            {group.versions.map((version) => (
              <VersionRow key={version.id} version={version} events={events} />
            ))}
          </div>
        </section>
      ))}
    </RadioGroup>
  )
}

function BibleVersionBody({ state, events }: { state: BibleVersionsState | null; events: BibleVersionEvents }) {
  const { bibleVersion: strings } = useMessages()
  if (state?.status === 'error') {
    return (
      <div className="flex flex-col items-center gap-4 py-4 text-center">
        <p className="text-sm">{strings.loadError}</p>
        <Button
          onClick={() => {
            events.handleRetry()
          }}
        >
          {strings.tryAgain}
        </Button>
      </div>
    )
  }
  if (state?.status !== 'success') return <LoadingState />
  return <VersionGroups state={state} events={events} />
}

/**
 * The Bible version sheet: the versions by language, the selected one marked, each with its download state and the
 * actions it allows. It stays open until the ViewModel pops it.
 */
export function BibleVersionContent({
  state,
  events,
}: {
  state: BibleVersionsState | null
  events: BibleVersionEvents
}) {
  const { bibleVersion: strings, preferences } = useMessages()
  const once = useOnce()
  return (
    <SheetDialog
      title={strings.title}
      doneLabel={preferences.done}
      onDismiss={() => {
        once(() => {
          events.handleDismiss()
        })
      }}
    >
      <p className="-mt-2 text-sm text-muted-foreground">{strings.description}</p>
      <BibleVersionBody state={state} events={events} />
    </SheetDialog>
  )
}
