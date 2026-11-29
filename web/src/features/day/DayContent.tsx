import { BookOpenText, Calendar, ChevronRight, CircleCheck, Sparkles, Trash2, Undo2 } from 'lucide-react'
import { useId, type ReactNode, type Ref } from 'react'

import { LoadingState } from '@/components/LoadingState'
import { ScreenHeader } from '@/components/ScreenHeader'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { Progress } from '@/components/ui/progress'
import { Textarea } from '@/components/ui/textarea'
import { useLocale, useMessages } from '@/i18n/I18nProvider'
import { formatLocalDateTime, formatPlanDate } from '@/lib/format'
import { useEchoedText } from '@/lib/useEchoedText'
import { PassageRow } from './PassageRow'
import { ReadDateDialog } from './ReadDateDialog'
import type { BookNames, DayEvents, DayLoaded } from './model'

function SummaryCard({ loaded }: { loaded: DayLoaded }) {
  const { day: strings } = useMessages()
  const locale = useLocale()
  const plannedDate = formatPlanDate(loaded.plannedReadDate, locale, { dateStyle: 'medium' })
  const progressText = strings.passagesProgress(loaded.completedPassagesCount, loaded.totalPassagesCount)
  const share = (loaded.completedPassagesCount / Math.max(loaded.totalPassagesCount, 1)) * 100
  return (
    <Card>
      <CardContent className="flex flex-col gap-2">
        <p className="text-sm text-muted-foreground">{strings.weekTitle(loaded.weekNumber)}</p>
        <Progress value={share} aria-label={progressText} />
        <p className="text-sm text-muted-foreground tabular-nums">{progressText}</p>
        {plannedDate && (
          <p className="flex justify-between gap-2 border-t pt-2 text-sm">
            <span>{strings.plannedReadDate}</span>
            <time dateTime={loaded.plannedReadDate ?? undefined} className="text-muted-foreground">
              {plannedDate}
            </time>
          </p>
        )}
      </CardContent>
    </Card>
  )
}

function PassagesSection({ loaded, bookNames, events }: { loaded: DayLoaded; bookNames: BookNames; events: DayEvents }) {
  const { day: strings } = useMessages()
  const titleId = useId()
  return (
    <section aria-labelledby={titleId} className="flex flex-col gap-2">
      <h2 id={titleId} className="px-1 text-sm font-semibold text-muted-foreground">
        {strings.passagesSection}
      </h2>
      <div className="overflow-hidden rounded-xl border bg-card text-card-foreground">
        <ul className="divide-y">
          {loaded.passageRows.map((row, index) => (
            <PassageRow
              key={`${row.bookId}-${String(row.chapterNumber ?? 0)}-${String(index)}`}
              row={row}
              rowIndex={index}
              bookNames={bookNames}
              events={events}
            />
          ))}
        </ul>
        <div className="border-t p-2">
          <Button
            variant="ghost"
            className="w-full justify-start text-primary hover:text-primary"
            onClick={() => {
              events.handleDayReadToggle()
            }}
          >
            {loaded.isRead ? <Undo2 aria-hidden /> : <CircleCheck aria-hidden />}
            {loaded.isRead ? strings.markDayUnread : strings.markDayRead}
          </Button>
        </div>
      </div>
    </section>
  )
}

/** A card-sized button that opens something, such as the daily study or the completed date editor. */
function RowButton({
  icon,
  title,
  subtitle,
  onClick,
}: {
  icon: ReactNode
  title: string
  subtitle?: string
  onClick: () => void
}) {
  return (
    <button
      type="button"
      onClick={onClick}
      className="flex w-full items-center gap-3 rounded-xl border bg-card p-4 text-left text-card-foreground transition-colors outline-none hover:bg-accent/50 focus-visible:ring-[3px] focus-visible:ring-ring/50 [&_svg]:shrink-0"
    >
      <span aria-hidden className="text-primary [&_svg]:size-5">
        {icon}
      </span>
      <span className="flex min-w-0 flex-1 flex-col">
        <span className="font-medium">{title}</span>
        {subtitle && <span className="text-sm text-muted-foreground">{subtitle}</span>}
      </span>
      <ChevronRight aria-hidden className="size-4 text-muted-foreground" />
    </button>
  )
}

function CompletedDateSection({ loaded, events }: { loaded: DayLoaded; events: DayEvents }) {
  const { day: strings } = useMessages()
  const locale = useLocale()
  const titleId = useId()
  const readDate = formatLocalDateTime(loaded.readDate, locale, { dateStyle: 'medium', timeStyle: 'short' })
  return (
    <section aria-labelledby={titleId} className="flex flex-col gap-2">
      <h2 id={titleId} className="px-1 text-sm font-semibold text-muted-foreground">
        {strings.completedDate}
      </h2>
      <RowButton
        icon={<Calendar />}
        title={readDate ?? strings.noDateSet}
        subtitle={strings.editCompletedDate}
        onClick={() => {
          events.handleEditDateClick()
        }}
      />
    </section>
  )
}

function NotesSection({
  loaded,
  events,
  notesRef,
}: {
  loaded: DayLoaded
  events: DayEvents
  notesRef?: Ref<HTMLTextAreaElement>
}) {
  const { day: strings } = useMessages()
  const titleId = useId()
  const [notes, changeNotes] = useEchoedText(loaded, (day) => day.notes, (text) => {
    events.handleNotesChange(text)
  })
  return (
    <section aria-labelledby={titleId} className="flex flex-col gap-2">
      <div className="flex items-center justify-between gap-2 px-1">
        <h2 id={titleId} className="text-sm font-semibold text-muted-foreground">
          {strings.notes}
        </h2>
        <Button
          variant="ghost"
          size="icon"
          aria-label={strings.clearNotes}
          className="text-destructive hover:text-destructive"
          onClick={() => {
            events.handleNotesClear()
          }}
        >
          <Trash2 aria-hidden />
        </Button>
      </div>
      <Textarea
        ref={notesRef}
        aria-labelledby={titleId}
        placeholder={strings.notesPlaceholder}
        className="min-h-32 bg-card"
        value={notes}
        onFocus={() => {
          events.handleNotesFocus()
        }}
        onChange={(event) => {
          changeNotes(event.target.value)
        }}
      />
    </section>
  )
}

interface Props {
  /** null while the day loads. */
  state: DayLoaded | null
  bookNames: BookNames
  events: DayEvents
  /** The notes field, so the screen can take its focus away when the ViewModel asks. */
  notesRef?: Ref<HTMLTextAreaElement>
}

/**
 * A reading plan day: its passages and their read state, the day's read state and completed date, and its notes. It
 * only draws the state and sends events; DayScreen connects it to the shared ViewModel, which navigates.
 */
export function DayContent({ state, bookNames, events, notesRef }: Props) {
  const strings = useMessages()
  return (
    <>
      <ScreenHeader
        title={state ? strings.day.dayTitle(state.dayIndex) : strings.loading}
        backLabel={strings.day.back}
        onBack={() => {
          events.handleBackClick()
        }}
        actions={
          state && (
            <Button
              variant="ghost"
              onClick={() => {
                events.handleAskAiClick()
              }}
            >
              <Sparkles aria-hidden />
              <span className="max-sm:sr-only">{strings.day.askAi}</span>
            </Button>
          )
        }
      />
      <main className="mx-auto flex max-w-3xl flex-col gap-6 px-4 py-6">
        {state ? (
          <>
            <SummaryCard loaded={state} />
            <PassagesSection loaded={state} bookNames={bookNames} events={events} />
            <RowButton
              icon={<BookOpenText />}
              title={strings.day.studyTitle}
              subtitle={strings.day.studySubtitle}
              onClick={() => {
                events.handleDayStudyClick()
              }}
            />
            {state.isRead && <CompletedDateSection loaded={state} events={events} />}
            <NotesSection loaded={state} events={events} notesRef={notesRef} />
            <ReadDateDialog datePicker={state.datePicker} events={events} />
          </>
        ) : (
          <LoadingState />
        )}
      </main>
    </>
  )
}
