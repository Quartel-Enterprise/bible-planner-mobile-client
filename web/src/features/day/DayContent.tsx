import { Calendar, CalendarCheck, Check, LoaderCircle, Lock, Sparkles, Trash2, Undo2 } from 'lucide-react'
import { useId, type ReactNode, type Ref } from 'react'

import { FrameHeader } from '@/components/FrameHeader'
import { ScreenBreadcrumb } from '@/components/ScreenBreadcrumb'
import { SkeletonBlock } from '@/components/SkeletonBlock'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card } from '@/components/ui/card'
import { Textarea } from '@/components/ui/textarea'
import { heroBadgeText, heroButtonLabel, heroSubtitle } from '@/features/study/format'
import { useLocale, useMessages } from '@/i18n/I18nProvider'
import { formatLocalDateTime, formatPlanDate } from '@/lib/format'
import { useEchoedText } from '@/lib/useEchoedText'
import { useMediaQuery } from '@/lib/useMediaQuery'
import { useScreenLabel } from '@/navigation/screenPath'
import { DaySkeleton } from './DaySkeleton'
import { PassageRow } from './PassageRow'
import { ReadDateDialog } from './ReadDateDialog'
import type { BookNames, DayEvents, DayLoaded, DayStudyCard } from './model'

/** The day's title over its week and its progress, beside the actions on the whole day. */
function DayHeading({ loaded, events }: { loaded: DayLoaded; events: DayEvents }) {
  const { day: strings } = useMessages()
  return (
    <div className="flex flex-wrap items-end justify-between gap-4">
      <div className="flex flex-col gap-1">
        <p className="text-sm text-muted-foreground">{strings.weekTitle(loaded.weekNumber)}</p>
        <h1 className="text-3xl leading-9 font-semibold tracking-tight">{strings.dayTitle(loaded.dayIndex)}</h1>
        <p className="text-sm text-muted-foreground tabular-nums">
          {strings.passagesProgress(loaded.completedPassagesCount, loaded.totalPassagesCount)}
        </p>
      </div>
      <div className="flex flex-wrap gap-2">
        <Button
          variant="outline"
          onClick={() => {
            events.handleAskAiClick()
          }}
        >
          <Sparkles aria-hidden />
          {strings.askAi}
        </Button>
        <Button
          variant="outline"
          onClick={() => {
            events.handleDayReadToggle()
          }}
        >
          {loaded.isRead ? <Undo2 aria-hidden /> : <Check aria-hidden />}
          {loaded.isRead ? strings.markDayUnread : strings.markDayRead}
        </Button>
      </div>
    </div>
  )
}

/** A row of a card: an icon, a title over a line of detail, and what the row ends with. */
function CardRow({
  icon,
  title,
  detail,
  action,
}: {
  icon: ReactNode
  title: ReactNode
  detail: ReactNode
  action?: ReactNode
}) {
  return (
    <div className="flex min-h-[52px] items-center gap-3 px-4 py-2">
      <span aria-hidden className="shrink-0 [&_svg]:size-[18px]">
        {icon}
      </span>
      <div className="flex min-w-0 flex-1 flex-col">
        {title}
        <div className="text-[13px] leading-[18px] text-muted-foreground">{detail}</div>
      </div>
      {action}
    </div>
  )
}

/** What the study's card shows beside and under its title, and ends with, by the card's state. */
function useStudyCardParts(
  card: DayStudyCard | null,
  /** The id of the card's title, which says what its button acts on. */
  titleId: string,
  events: DayEvents,
): { badge: ReactNode; detail: ReactNode; action: ReactNode } {
  const strings = useMessages()
  const { study: studyStrings } = strings
  const hero = card?.hero
  if (!card || !hero) {
    return {
      badge: null,
      detail: (
        <>
          <span className="sr-only">{strings.loading}</span>
          <SkeletonBlock className="my-1 h-3 w-40 max-w-full" />
        </>
      ),
      action: <SkeletonBlock className="h-9 w-20" />,
    }
  }
  const onClick = () => {
    events.handleStudyCardClick()
  }
  // Why: a study being written is followed in its own screen, which the card's click opens meanwhile.
  if (card.isGenerating) {
    return {
      badge: null,
      detail: (
        <span role="status">{studyStrings.dayPhases[card.currentPhaseIndex] ?? studyStrings.generatingTitle}</span>
      ),
      action: (
        <Button aria-describedby={titleId} onClick={onClick}>
          {studyStrings.buttons.view}
        </Button>
      ),
    }
  }
  const badgeText = heroBadgeText(hero, studyStrings)
  return {
    badge:
      hero.badge === 'loading' ? (
        <span role="status" aria-label={strings.loading}>
          <SkeletonBlock className="h-5 w-12 rounded-full" />
        </span>
      ) : (
        badgeText !== null && <StudyBadge>{badgeText}</StudyBadge>
      ),
    detail: heroSubtitle(hero, studyStrings.dayHints, studyStrings),
    action: (
      <Button aria-describedby={titleId} disabled={hero.isStarting} aria-busy={hero.isStarting} onClick={onClick}>
        {hero.isStarting && <LoaderCircle aria-hidden className="animate-spin" />}
        {heroButtonLabel(hero, studyStrings)}
      </Button>
    ),
  }
}

/** The free quota, Pro or generated mark beside the study's title, neutral so the card's button is its only accent. */
function StudyBadge({ children }: { children: ReactNode }) {
  return (
    <Badge variant="secondary" className="rounded-full font-bold text-muted-foreground">
      {children}
    </Badge>
  )
}

/*
 * Why: the daily study is what the screen leads to, so its button is the screen's only filled one. The card says what
 * the study costs beside its title, and the click is the card ViewModel's to decide, as on the other UIs: it starts
 * the study and opens its screen, opens the one that exists, offers to unlock or subscribe once the free analyses run
 * out, or asks to log in. The card loads apart from the day, with a placeholder of its own.
 */
function StudyCard({ card, events }: { card: DayStudyCard | null; events: DayEvents }) {
  const { day: strings } = useMessages()
  const titleId = useId()
  const { badge, detail, action } = useStudyCardParts(card, titleId, events)
  return (
    <Card role="group" aria-labelledby={titleId} className="gap-0 py-1">
      <CardRow
        // Why: a lock once the free analyses ran out, as the study's own screen and the other UIs' card draw it.
        icon={card?.hero?.isLocked ? <Lock className="text-primary" /> : <Sparkles className="text-primary" />}
        title={
          <div className="flex flex-wrap items-center gap-2">
            <h2 id={titleId} className="text-sm font-medium">
              {strings.studyTitle}
            </h2>
            {badge}
          </div>
        }
        detail={detail}
        action={action}
      />
    </Card>
  )
}

function PassagesCard({ loaded, bookNames, events }: { loaded: DayLoaded; bookNames: BookNames; events: DayEvents }) {
  const { day: strings } = useMessages()
  const titleId = useId()
  return (
    <Card role="group" aria-labelledby={titleId} className="gap-0 overflow-hidden py-0">
      <h2 id={titleId} className="px-4 pt-4 pb-2.5 text-base leading-6 font-semibold">
        {strings.passagesSection}
      </h2>
      <ul className="divide-y border-t">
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
    </Card>
  )
}

/** The day's planned date and, once the day is read, when it was completed, which can be edited. */
function DatesCard({ loaded, events }: { loaded: DayLoaded; events: DayEvents }) {
  const { day: strings } = useMessages()
  const locale = useLocale()
  const plannedDate = formatPlanDate(loaded.plannedReadDate, locale, { dateStyle: 'medium' })
  const readDate = formatLocalDateTime(loaded.readDate, locale, { dateStyle: 'medium', timeStyle: 'short' })
  if (!plannedDate && !loaded.isRead) return null
  return (
    <Card className="gap-0 divide-y py-1">
      {plannedDate && (
        <CardRow
          icon={<Calendar className="text-muted-foreground" />}
          title={<span className="text-sm font-medium">{strings.plannedReadDate}</span>}
          detail={<time dateTime={loaded.plannedReadDate ?? undefined}>{plannedDate}</time>}
        />
      )}
      {loaded.isRead && (
        <CardRow
          icon={<CalendarCheck className="text-muted-foreground" />}
          title={<span className="text-sm font-medium">{strings.completedDate}</span>}
          detail={readDate ? <time dateTime={loaded.readDate ?? undefined}>{readDate}</time> : strings.noDateSet}
          action={
            <Button
              variant="outline"
              size="sm"
              aria-label={strings.editCompletedDate}
              onClick={() => {
                events.handleEditDateClick()
              }}
            >
              {strings.edit}
            </Button>
          }
        />
      )}
    </Card>
  )
}

function NotesCard({
  notes,
  onNotesChange,
  events,
  notesRef,
}: {
  /** What the field shows: the stored notes, or what the user typed since. */
  notes: string
  onNotesChange: (notes: string) => void
  events: DayEvents
  notesRef?: Ref<HTMLTextAreaElement>
}) {
  const { day: strings } = useMessages()
  const fieldId = useId()
  return (
    <Card className="gap-2.5 p-4">
      <div className="flex items-center justify-between gap-2">
        <label htmlFor={fieldId} className="text-base leading-6 font-semibold">
          {strings.notes}
        </label>
        <Button
          variant="outline"
          size="icon"
          aria-label={strings.clearNotes}
          className="-my-1.5 -me-1.5 text-muted-foreground"
          onClick={() => {
            events.handleNotesClear()
          }}
        >
          <Trash2 aria-hidden />
        </Button>
      </div>
      <Textarea
        ref={notesRef}
        id={fieldId}
        placeholder={strings.notesPlaceholder}
        className="min-h-24"
        value={notes}
        onFocus={() => {
          events.handleNotesFocus()
        }}
        onChange={(event) => {
          onNotesChange(event.target.value)
        }}
      />
    </Card>
  )
}

interface LoadedProps {
  loaded: DayLoaded
  studyCard: DayStudyCard | null
  bookNames: BookNames
  events: DayEvents
  notesRef?: Ref<HTMLTextAreaElement>
}

/*
 * Why: the desktop reads the passages and the notes in a wide column with the study and the dates beside them, while
 * a tablet and a phone lead with the study in one column. The cards are placed in the order each layout reads, rather
 * than reordered with CSS, so the keyboard and a screen reader go through them as the page shows them.
 */
function DayCards({ loaded, studyCard, bookNames, events, notesRef }: LoadedProps) {
  const isDesktop = useMediaQuery('(min-width: 1024px)')
  /*
   * Why: the notes' draft is kept here, above the two layouts, since the cards are mounted again when the window
   * crosses from one to the other (a tablet turned on its side), and the draft tells the user's typing from the
   * state's late echoes of it.
   */
  const [draftNotes, changeNotes] = useEchoedText(loaded, (day) => day.notes, (text) => {
    events.handleNotesChange(text)
  })
  const study = <StudyCard card={studyCard} events={events} />
  const passages = <PassagesCard loaded={loaded} bookNames={bookNames} events={events} />
  const dates = <DatesCard loaded={loaded} events={events} />
  const notes = <NotesCard notes={draftNotes} onNotesChange={changeNotes} events={events} notesRef={notesRef} />
  if (isDesktop) {
    return (
      <div className="grid grid-cols-[minmax(0,2fr)_minmax(0,1fr)] items-start gap-6">
        <div className="flex flex-col gap-6">
          {passages}
          {notes}
        </div>
        <div className="flex flex-col gap-6">
          {study}
          {dates}
        </div>
      </div>
    )
  }
  return (
    <div className="flex flex-col gap-4 md:gap-6">
      {study}
      {passages}
      {dates}
      {notes}
    </div>
  )
}

interface Props {
  /** null while the day loads. */
  state: DayLoaded | null
  /** The day study's card; null until its first state arrives. */
  studyCard: DayStudyCard | null
  bookNames: BookNames
  events: DayEvents
  /** The notes field, so the screen can take its focus away when the ViewModel asks. */
  notesRef?: Ref<HTMLTextAreaElement>
}

/**
 * A reading plan day, inside the app's frame: where it is in the plan, its passages and their read state, the daily
 * study, the day's read state and dates, and its notes. It only draws the state and sends events; DayScreen connects
 * it to the shared ViewModel, which navigates.
 */
export function DayContent({ state, studyCard, bookNames, events, notesRef }: Props) {
  const strings = useMessages()
  const title = state ? strings.day.dayTitle(state.dayIndex) : null
  // Why: going back to the tab sends the day's own back event, and a screen pushed over the day names it.
  useScreenLabel(title, () => {
    events.handleBackClick()
  })
  return (
    <>
      <FrameHeader>
        <ScreenBreadcrumb
          groups={state ? [strings.day.weekTitle(state.weekNumber)] : []}
          current={title ?? strings.loading}
        />
      </FrameHeader>
      <main className="mx-auto flex w-full max-w-6xl flex-col gap-4 p-4 md:gap-6 md:p-6 lg:px-8">
        {state ? (
          <>
            <DayHeading loaded={state} events={events} />
            <DayCards
              loaded={state}
              studyCard={studyCard}
              bookNames={bookNames}
              events={events}
              notesRef={notesRef}
            />
            <ReadDateDialog datePicker={state.datePicker} events={events} />
          </>
        ) : (
          <DaySkeleton />
        )}
      </main>
    </>
  )
}
