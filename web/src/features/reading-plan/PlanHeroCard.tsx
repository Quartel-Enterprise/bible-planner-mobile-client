import { Check, CircleCheck, History, Trophy, Zap } from 'lucide-react'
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

/*
 * Why: the hero's read button opens the reader on the other UIs; the web has no reader yet, so the hero offers marking
 * the day read, which the plan list also does.
 */
function MarkReadButton({ day, events }: { day: PlanDayRef; events: ReadingPlanEvents }) {
  const { readingPlan: strings } = useMessages()
  return (
    <Button
      className="mt-2 w-full sm:w-auto"
      onClick={() => {
        events.handleDayReadClick(day.weekNumber, day.dayNumber)
      }}
    >
      <Check aria-hidden />
      {strings.markAsRead}
    </Button>
  )
}

function Kicker({ icon, children }: { icon?: ReactNode; children: ReactNode }) {
  return (
    <p className="flex items-center gap-1.5 text-xs font-semibold tracking-wide text-primary uppercase [&_svg]:size-4">
      {icon}
      {children}
    </p>
  )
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
      <div className="flex items-baseline justify-between gap-2">
        <Kicker icon={kicker.icon}>{kicker.text}</Kicker>
        {date && <span className="text-sm text-muted-foreground">{date}</span>}
      </div>
      <h2 className="text-2xl font-bold">{readingLabel(day.passages, bookNames)}</h2>
      <p className="text-sm">{dayText(status.mode, day, status.totalDays, strings)}</p>
      {note && <p className="text-sm text-muted-foreground">{note}</p>}
      <MarkReadButton day={day} events={events} />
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
      <h2 className="text-2xl font-bold">{readingLabel(day.passages, bookNames)}</h2>
      <p className="text-sm">{date ? strings.heroBehindDay(day.globalIndex, date) : strings.dayNumber(day.globalIndex)}</p>
      <p className="text-sm text-muted-foreground">{strings.daysBehindReassure(status.daysBehind)}</p>
      <MarkReadButton day={day} events={events} />
      {today && (
        <Button
          variant="link"
          className="h-auto self-start px-0 whitespace-normal"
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
      <Trophy aria-hidden className="size-10 text-primary" />
      <h2 className="text-xl font-bold">{strings.doneTitle}</h2>
      <p className="text-sm text-muted-foreground">{strings.doneSubtitle(status.totalDays)}</p>
    </div>
  )
}

/** Today's reading, or where to pick up, with the button to mark it read; a trophy once the plan is done. */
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
    <Card className="border-primary/30 bg-primary/10">
      <CardContent className="flex flex-col gap-1.5">{content}</CardContent>
    </Card>
  )
}
