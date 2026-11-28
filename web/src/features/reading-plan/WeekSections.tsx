import { ChevronDown, ChevronUp, CircleCheck } from 'lucide-react'
import { useId } from 'react'

import { Button } from '@/components/ui/button'
import { Collapsible, CollapsibleContent, CollapsibleTrigger } from '@/components/ui/collapsible'
import { Progress } from '@/components/ui/progress'
import { useMessages } from '@/i18n/I18nProvider'
import type { ReadingPlanMessages } from '@/i18n/messages'
import { cn } from '@/lib/utils'
import { DayRow } from './DayRow'
import { weekElementId } from './format'
import type { BookNames, ReadingPlanEvents, Week, WeekSection } from './model'

interface WeekProps {
  week: Week
  group: string
  flashTargetGlobalIndex: number
  bookNames: BookNames
  events: ReadingPlanEvents
}

/** A week that expands into its days; the ViewModel keeps which weeks are open. */
function WeekItem({ week, group, flashTargetGlobalIndex, bookNames, events }: WeekProps) {
  const { readingPlan: strings } = useMessages()
  const isCurrent = group === 'current'
  return (
    <li id={weekElementId(week.number)} className="scroll-mt-[calc(var(--header-height,4rem)+1rem)] rounded-xl border bg-card text-card-foreground">
      <Collapsible
        open={week.isExpanded}
        onOpenChange={() => {
          events.handleWeekExpandClick(week.number)
        }}
      >
        <CollapsibleTrigger className="flex w-full items-center gap-3 rounded-xl px-4 py-3 text-left outline-none focus-visible:ring-[3px] focus-visible:ring-ring/50">
          {group === 'completed' && <CircleCheck aria-hidden className="size-6 shrink-0 text-green-600 dark:text-green-400" />}
          <span className="flex min-w-0 flex-1 flex-col gap-1">
            <span className={cn('font-semibold', !isCurrent && 'text-muted-foreground')}>
              {strings.weekNumber(week.number)}
            </span>
            <span className="flex items-center gap-3 text-sm text-muted-foreground">
              {strings.weekProgressSummary(week.readDaysCount, week.totalDays)}
              {isCurrent && (
                <Progress
                  className="max-w-40"
                  aria-hidden
                  value={(week.readDaysCount / Math.max(week.totalDays, 1)) * 100}
                />
              )}
            </span>
          </span>
          <ChevronDown
            aria-hidden
            className={cn('size-5 shrink-0 text-muted-foreground transition-transform', week.isExpanded && 'rotate-180')}
          />
        </CollapsibleTrigger>
        <CollapsibleContent>
          <ul className="flex flex-col gap-1 px-1 pb-2">
            {week.days.map((day) => (
              <DayRow
                key={day.globalIndex}
                weekNumber={week.number}
                day={day}
                isFlashing={flashTargetGlobalIndex !== 0 && day.globalIndex === flashTargetGlobalIndex}
                bookNames={bookNames}
                events={events}
              />
            ))}
          </ul>
        </CollapsibleContent>
      </Collapsible>
    </li>
  )
}

function sectionTitle(group: string, isBehind: boolean, strings: ReadingPlanMessages): string {
  switch (group) {
    case 'current':
      return isBehind ? strings.section.currentBehind : strings.section.current
    case 'completed':
      return strings.section.completed
    default:
      return strings.section.upcoming
  }
}

interface Props {
  sections: readonly WeekSection[]
  isBehind: boolean
  flashTargetGlobalIndex: number
  bookNames: BookNames
  events: ReadingPlanEvents
}

function SectionBlock({ section, isBehind, flashTargetGlobalIndex, bookNames, events }: Omit<Props, 'sections'> & { section: WeekSection }) {
  const { readingPlan: strings } = useMessages()
  const titleId = useId()
  const listId = useId()
  const totalWeeks = section.totalWeeks
  return (
    <section aria-labelledby={titleId} className="flex flex-col gap-2">
      <h2 id={titleId} className="px-1 text-xs font-semibold tracking-wide text-muted-foreground uppercase">
        {sectionTitle(section.group, isBehind, strings)}
      </h2>
      <ul id={listId} className="flex flex-col gap-2">
        {section.weeks.map((week) => (
          <WeekItem
            key={week.number}
            week={week}
            group={section.group}
            flashTargetGlobalIndex={flashTargetGlobalIndex}
            bookNames={bookNames}
            events={events}
          />
        ))}
      </ul>
      {totalWeeks != null && (
        <Button
          variant="ghost"
          className="self-start"
          aria-expanded={section.isExpanded}
          aria-controls={listId}
          onClick={() => {
            if (section.group === 'completed') events.handleToggleCompletedExpanded()
            else events.handleToggleUpcomingExpanded()
          }}
        >
          {section.isExpanded ? <ChevronUp aria-hidden /> : <ChevronDown aria-hidden />}
          {section.isExpanded ? strings.seeLess : strings.seeMoreWeeks(Math.max(totalWeeks - section.weeks.length, 0))}
        </Button>
      )}
    </section>
  )
}

/** The plan's weeks in their groups (this week, up next, completed), each group collapsed to a few weeks. */
export function WeekSections({ sections, ...rest }: Props) {
  return (
    <div className="flex flex-col gap-6">
      {sections.map((section) => (
        <SectionBlock key={section.group} section={section} {...rest} />
      ))}
    </div>
  )
}
