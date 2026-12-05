import { ExternalLink } from 'lucide-react'

import { FrameHeader } from '@/components/FrameHeader'
import { LoadingState } from '@/components/LoadingState'
import { ScreenBreadcrumb } from '@/components/ScreenBreadcrumb'
import { SegmentedSwitch } from '@/components/SegmentedSwitch'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card } from '@/components/ui/card'
import { useLocale, useMessages } from '@/i18n/I18nProvider'
import { useOnce } from '@/lib/useOnce'
import { cn } from '@/lib/utils'
import { useScreenLabel } from '@/navigation/screenPath'
import { relativeDateText, tabTitle } from './format'
import type { ReleaseNote, ReleaseNotesEvents, ReleaseNotesState } from './model'

/*
 * Why: the tags are neutral, the latest one on the secondary surface and the upcoming one outlined, so no tag
 * competes with the versions; the only primary left on the screen is the small bullet before each change.
 */
function NoteTag({ type }: { type: string }) {
  const { releaseNotes: strings } = useMessages()
  if (type === 'latest') {
    return (
      <Badge variant="secondary" className="text-[11px] font-bold">
        {strings.tagLatest}
      </Badge>
    )
  }
  if (type === 'upcoming') {
    return (
      <Badge variant="outline" className="text-[11px] font-bold text-muted-foreground">
        {strings.tagUpcoming}
      </Badge>
    )
  }
  return null
}

/** A released version's title opens its GitHub page; its stretched hit area makes the whole card clickable. */
function VersionTitle({ note, events }: { note: ReleaseNote; events: ReleaseNotesEvents }) {
  if (!note.isClickable) return note.version
  return (
    <button
      type="button"
      className="rounded-sm text-left outline-none after:absolute after:inset-0 after:rounded-xl focus-visible:after:ring-[3px] focus-visible:after:ring-ring/50"
      onClick={() => {
        events.handleVersionClick(note.version)
      }}
    >
      {note.version}
    </button>
  )
}

/*
 * Why: a released version opens its GitHub page, so its card is clickable, through its title alone (the heading, date
 * and changes stay plain content for assistive technology); an upcoming one has no page yet and stays a plain card.
 */
function NoteCard({ note, events }: { note: ReleaseNote; events: ReleaseNotesEvents }) {
  const { releaseNotes: strings } = useMessages()
  const locale = useLocale()
  const date = note.date ? relativeDateText(note.date, strings, locale) : null
  return (
    <Card className={cn('relative gap-0 px-5 py-4', note.isClickable && 'transition-colors hover:bg-accent/50')}>
      <div className="flex items-start justify-between gap-3">
        <div className="min-w-0">
          <h2 className="text-xl leading-7 font-semibold">
            <VersionTitle note={note} events={events} />
          </h2>
          {date && <p className="text-xs text-muted-foreground">{date}</p>}
        </div>
        <NoteTag type={note.type} />
      </div>
      <ul className="mt-2.5 flex flex-col gap-2 text-sm leading-5">
        {note.changes.map((change, index) => (
          // Why: a release can list the same change twice; its position tells the items apart.
          <li key={index} className="flex gap-2.5">
            <span aria-hidden className="font-bold text-primary">
              •
            </span>
            <span>{change}</span>
          </li>
        ))}
      </ul>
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
 * The release notes, inside the app's frame: the tabs the ViewModel offers (latest, upcoming, past) and the current
 * tab's versions, each with its changes. A released version opens its GitHub page, and the button beside the
 * breadcrumb the list of every release.
 */
export function ReleaseNotesContent({
  state,
  events,
}: {
  state: ReleaseNotesState | null
  /** null until the presenter exists, when there is nothing to send events to. */
  events: ReleaseNotesEvents | null
}) {
  const { releaseNotes: strings } = useMessages()
  const once = useOnce()
  /*
   * Why: going back one screen, from the breadcrumb or from a tab, sends the screen's own back, which is tracked.
   * Before the presenter exists there is no ViewModel to hear it, so the screen leaves no back and the app pops it.
   */
  const leave = events
    ? () => {
        once(() => {
          events.handleBackClick()
        })
      }
    : undefined
  useScreenLabel(strings.title, leave)
  return (
    <>
      <FrameHeader>
        <ScreenBreadcrumb current={strings.title} />
        <Button
          variant="outline"
          size="sm"
          className="ms-auto shrink-0"
          disabled={!events}
          onClick={() => {
            events?.handleAllReleasesClick()
          }}
        >
          <ExternalLink aria-hidden />
          {strings.openOnGithub}
        </Button>
      </FrameHeader>
      <main className="mx-auto w-full max-w-3xl p-4 md:p-6 lg:px-8">
        {/* Why: the breadcrumb shows the screen's name; the heading keeps it for screen readers. */}
        <h1 className="sr-only">{strings.title}</h1>
        {state && events ? <ReleaseNotesBody state={state} events={events} /> : <LoadingState />}
      </main>
    </>
  )
}
