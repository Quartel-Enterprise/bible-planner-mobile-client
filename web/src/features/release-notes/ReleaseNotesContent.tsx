import { ExternalLink } from 'lucide-react'

import { LoadingState } from '@/components/LoadingState'
import { ScreenHeader } from '@/components/ScreenHeader'
import { SegmentedSwitch } from '@/components/SegmentedSwitch'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card } from '@/components/ui/card'
import { useLocale, useMessages } from '@/i18n/I18nProvider'
import { useOnce } from '@/lib/useOnce'
import { relativeDateText, tabTitle } from './format'
import type { ReleaseNote, ReleaseNotesEvents, ReleaseNotesState } from './model'

function NoteTag({ type }: { type: string }) {
  const { releaseNotes: strings } = useMessages()
  if (type === 'latest') return <Badge>{strings.tagLatest}</Badge>
  if (type === 'upcoming') return <Badge variant="secondary">{strings.tagUpcoming}</Badge>
  return null
}

function NoteBody({ note }: { note: ReleaseNote }) {
  const { releaseNotes: strings } = useMessages()
  const locale = useLocale()
  const date = note.date ? relativeDateText(note.date, strings, locale) : null
  return (
    <>
      <div className="flex items-start justify-between gap-3">
        <div className="min-w-0">
          <h2 className="text-xl font-bold">{note.version}</h2>
          {date && <p className="text-xs text-muted-foreground">{date}</p>}
        </div>
        <NoteTag type={note.type} />
      </div>
      <ul className="mt-3 flex flex-col gap-2 text-sm text-muted-foreground">
        {note.changes.map((change, index) => (
          // Why: a release can list the same change twice; its position tells the items apart.
          <li key={index} className="flex gap-2">
            <span aria-hidden className="text-primary">
              •
            </span>
            <span>{change}</span>
          </li>
        ))}
      </ul>
    </>
  )
}

/*
 * Why: a released version opens its GitHub page, so its whole card is a link-like button; an upcoming one has no page
 * yet and stays a plain card.
 */
function NoteCard({ note, events }: { note: ReleaseNote; events: ReleaseNotesEvents }) {
  if (!note.isClickable) {
    return (
      <Card className="gap-0 p-4">
        <NoteBody note={note} />
      </Card>
    )
  }
  return (
    <Card className="gap-0 p-0 transition-colors hover:bg-accent/50">
      <button
        type="button"
        className="rounded-xl p-4 text-left outline-none focus-visible:ring-[3px] focus-visible:ring-ring/50"
        onClick={() => {
          events.handleVersionClick(note.version)
        }}
      >
        <NoteBody note={note} />
      </button>
    </Card>
  )
}

function ReleaseNotesBody({ state, events }: { state: ReleaseNotesState; events: ReleaseNotesEvents }) {
  const { releaseNotes: strings } = useMessages()
  if (state.status === 'error') {
    return <p className="px-6 py-12 text-center text-sm text-destructive">{strings.errorLoading}</p>
  }
  if (state.status !== 'success') return <LoadingState />
  return (
    <div className="flex flex-col gap-4">
      {state.tabs.length > 1 && state.currentTab && (
        <SegmentedSwitch
          label={strings.title}
          value={state.currentTab}
          options={state.tabs.map((tab) => ({ value: tab, label: tabTitle(tab, strings) }))}
          onChange={(tab) => {
            events.handleTabSelected(tab)
          }}
        />
      )}
      {state.notes.map((note) => (
        <NoteCard key={note.version} note={note} events={events} />
      ))}
    </div>
  )
}

/**
 * The release notes: the tabs the ViewModel offers (latest, upcoming, past) and the current tab's versions, each with
 * its changes. A released version opens its GitHub page, and the header's button the list of every release.
 */
export function ReleaseNotesContent({
  state,
  events,
}: {
  state: ReleaseNotesState | null
  events: ReleaseNotesEvents
}) {
  const { releaseNotes: strings } = useMessages()
  const once = useOnce()
  return (
    <>
      <ScreenHeader
        title={strings.title}
        backLabel={strings.back}
        onBack={() => {
          once(() => {
            events.handleBackClick()
          })
        }}
        actions={
          <Button
            variant="ghost"
            size="icon"
            aria-label={strings.openOnGithub}
            onClick={() => {
              events.handleAllReleasesClick()
            }}
          >
            <ExternalLink aria-hidden />
          </Button>
        }
      />
      <main className="mx-auto max-w-3xl px-4 py-4">
        {state ? <ReleaseNotesBody state={state} events={events} /> : <LoadingState />}
      </main>
    </>
  )
}
