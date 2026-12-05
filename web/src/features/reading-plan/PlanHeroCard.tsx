import { Award, BookOpenText, Check, CircleCheck, History, Zap } from 'lucide-react'
import type { ReactNode } from 'react'

import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { useLocale, useMessages } from '@/i18n/I18nProvider'
import type { ReadingPlanMessages } from '@/i18n/messages'
import { readingLabel, shortPlanDate } from './format'
import type { BookNames, PlanDayRef, PlanStatus, ReadingPlanEvents } from './model'

interface Props {
  status: PlanStatus
  bookNames: BookNames
  events: ReadingPlanEvents
}

function readLabel(mode: string, strings: ReadingPlanMessages): string {
  switch (mode) {
    case 'new':
      return strings.heroRead.start
    case 'caught_up':
      return strings.heroRead.readAhead
    case 'ahead':
      return strings.heroRead.continue
    default:
      return strings.heroRead.readNow
  }
}

/*
 * Why: as on the other UIs, the hero leads to the reading: its button, the screen's only filled one, opens the day, and
 * a plan that is behind resumes in the reader, on the day's first unread chapter. Marking the day read without opening
 * it stays beside it, outlined: where the other UIs draw a circle, and also on a plan that is behind, as the web did
 * before it had a reader.
 */
function HeroActions({
  readText,
  onRead,
  day,
  events,
}: {
  readText: string
  onRead: () => void
  day: PlanDayRef
  events: ReadingPlanEvents
}) {
  const { readingPlan: strings } = useMessages()
  return (
    <div className="mt-3.5 flex flex-wrap gap-2">
      <Button onClick={onRead}>
        <BookOpenText aria-hidden />
        {readText}
      </Button>
      <Button
        variant="outline"
        onClick={() => {
          events.handleDayReadClick(day.weekNumber, day.dayNumber)
        }}
      >
        <Check aria-hidden />
        {strings.markAsRead}
      </Button>
    </div>
  )
}

function Kicker({ icon, children }: { icon?: ReactNode; children: ReactNode }) {
  return (
    <p className="flex items-center gap-1.5 text-xs font-medium tracking-wider text-muted-foreground uppercase [&_svg]:size-3.5">
      {icon}
      {children}
    </p>
  )
}

function Passage({ children }: { children: ReactNode }) {
  return <h2 className="mt-0.5 text-2xl leading-8 font-semibold tracking-tight">{children}</h2>
}

function Note({ children }: { children: ReactNode }) {
  return <p className="mt-1 text-[13px] leading-[18px] text-muted-foreground">{children}</p>
}

function kickerFor(mode: string, strings: ReadingPlanMessages): { text: string; icon?: ReactNode } {
  switch (mode) {
    case 'new':
      return { text: strings.heroKicker.new }
    case 'caught_up':
      return { text: strings.heroKicker.caughtUp, icon: <CircleCheck aria-hidden /> }
    case 'ahead':
      return { text: strings.heroKicker.ahead, icon: <Zap aria-hidden /> }
    default:
      return { text: strings.heroKicker.today }
  }
}

function dayText(mode: string, day: PlanDayRef, totalDays: number, strings: ReadingPlanMessages): string {
  switch (mode) {
    case 'ahead':
      return strings.heroNextDay(day.globalIndex)
    case 'caught_up':
      return strings.heroTomorrowDay(day.globalIndex)
    default:
      return strings.heroDayOfTotal(day.globalIndex, totalDays)
  }
}

function noteFor(status: PlanStatus, strings: ReadingPlanMessages): string | null {
  switch (status.mode) {
    case 'new':
      return strings.heroNewNote
    case 'caught_up':
      return strings.heroCaughtUpNote
    case 'ahead':
      return strings.daysAheadNote(status.daysAhead)
    default:
      return null
  }
}

function StandardHero({ status, day, bookNames, events }: Props & { day: PlanDayRef }) {
  const { readingPlan: strings } = useMessages()
  const locale = useLocale()
  const kicker = kickerFor(status.mode, strings)
  // Why: ahead and caught up show a later day, so its date would read as today's.
  const showsDate = status.mode !== 'ahead' && status.mode !== 'caught_up'
  const date = showsDate ? shortPlanDate(day.plannedReadDate, locale) : null
  const note = noteFor(status, strings)
  return (
    <>
      <div className="flex items-center justify-between gap-2">
        <Kicker icon={kicker.icon}>{kicker.text}</Kicker>
        {date && <span className="text-[13px] text-muted-foreground">{date}</span>}
      </div>
      <Passage>{readingLabel(day.passages, bookNames)}</Passage>
      <p className="text-sm text-muted-foreground">{dayText(status.mode, day, status.totalDays, strings)}</p>
      {note && <Note>{note}</Note>}
      <HeroActions
        readText={readLabel(status.mode, strings)}
        onRead={() => {
          events.handleDayClick(day.weekNumber, day.dayNumber)
        }}
        day={day}
        events={events}
      />
    </>
  )
}

function BehindHero({ status, day, bookNames, events }: Props & { day: PlanDayRef }) {
  const { readingPlan: strings } = useMessages()
  const locale = useLocale()
  const today = status.todayDay
  const date = shortPlanDate(day.plannedReadDate, locale)
  return (
    <>
      <Kicker icon={<History aria-hidden />}>{strings.heroKicker.behind}</Kicker>
      <Passage>{readingLabel(day.passages, bookNames)}</Passage>
      <p className="text-sm text-muted-foreground">
        {date ? strings.heroBehindDay(day.globalIndex, date) : strings.dayNumber(day.globalIndex)}
      </p>
      <Note>{strings.daysBehindReassure(status.daysBehind)}</Note>
      <HeroActions
        readText={strings.heroRead.resume}
        onRead={() => {
          events.handleResumeReadingClick(day.weekNumber, day.dayNumber)
        }}
        day={day}
        events={events}
      />
      {today && (
        <Button
          variant="link"
          className="mt-1 h-auto min-h-9 self-start px-0 text-left whitespace-normal"
          onClick={() => {
            events.handleSkipToTodayClick()
          }}
        >
          {strings.heroSkipToToday(today.globalIndex, readingLabel(today.passages, bookNames))}
        </Button>
      )}
    </>
  )
}

function DoneHero({ status }: { status: PlanStatus }) {
  const { readingPlan: strings } = useMessages()
  return (
    <div className="flex flex-col items-center gap-1 text-center">
      <Award aria-hidden className="size-8 text-primary" />
      <h2 className="text-[22px] leading-7 font-semibold tracking-tight">{strings.doneTitle}</h2>
      <p className="text-sm text-muted-foreground">{strings.doneSubtitle(status.totalDays)}</p>
    </div>
  )
}

/**
 * Today's reading, or where to pick up, with the button that opens it, the screen's only filled button, and the one
 * that marks it read; a medal once the plan is done.
 */
export function PlanHeroCard({ status, bookNames, events }: Props) {
  const day = status.nextDay
  let content: ReactNode = null
  if (status.mode === 'done') {
    content = <DoneHero status={status} />
  } else if (day && status.mode === 'behind') {
    content = <BehindHero status={status} day={day} bookNames={bookNames} events={events} />
  } else if (day) {
    content = <StandardHero status={status} day={day} bookNames={bookNames} events={events} />
  }
  if (!content) return null
  return (
    <Card className="gap-0 py-5">
      <CardContent className="flex flex-col gap-0.5 px-5">{content}</CardContent>
    </Card>
  )
}
