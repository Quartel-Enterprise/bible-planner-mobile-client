import { Check, ChevronDown, ChevronUp } from 'lucide-react'
import { useId } from 'react'

import { Button } from '@/components/ui/button'
import { Card } from '@/components/ui/card'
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
    <li id={weekElementId(week.number)} className="scroll-mt-[calc(var(--header-height,4rem)+1rem)]">
      <Card className="gap-0 overflow-hidden py-0">
        <Collapsible
          open={week.isExpanded}
          onOpenChange={() => {
            events.handleWeekExpandClick(week.number)
          }}
        >
          <CollapsibleTrigger className="flex min-h-[52px] w-full items-center gap-3 px-4 py-2 text-left outline-none focus-visible:ring-[3px] focus-visible:ring-ring/50 focus-visible:ring-inset">
            {group === 'completed' && (
              <span
                aria-hidden
                className="flex size-[18px] shrink-0 items-center justify-center rounded-full bg-primary text-primary-foreground"
              >
                <Check className="size-3" strokeWidth={3} />
              </span>
            )}
            <span className="flex min-w-0 flex-1 flex-col">
              <span className={cn('text-sm leading-5', isCurrent ? 'font-semibold' : 'font-medium')}>
                {strings.weekNumber(week.number)}
              </span>
              <span className="text-[13px] leading-[18px] text-muted-foreground">
                {strings.weekProgressSummary(week.readDaysCount, week.totalDays)}
              </span>
              {isCurrent && (
                <Progress
                  className="mt-2 h-1"
                  aria-hidden
                  value={(week.readDaysCount / Math.max(week.totalDays, 1)) * 100}
                />
              )}
            </span>
            <ChevronDown
              aria-hidden
              className={cn('size-4 shrink-0 text-muted-foreground transition-transform', week.isExpanded && 'rotate-180')}
            />
          </CollapsibleTrigger>
          <CollapsibleContent>
            <ul>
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
      </Card>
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
    <section aria-labelledby={titleId} className="flex flex-col gap-3">
      <h2
        id={titleId}
        className={cn(
          'mt-1 text-xs font-medium tracking-wider uppercase',
          section.group !== 'current' && 'text-muted-foreground',
        )}
      >
        {sectionTitle(section.group, isBehind, strings)}
      </h2>
      <ul id={listId} className="flex flex-col gap-3">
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
          size="sm"
          className="self-center"
          aria-expanded={section.isExpanded}
          aria-controls={listId}
          onClick={() => {
            if (section.group === 'completed') events.handleToggleCompletedExpanded()
            else events.handleToggleUpcomingExpanded()
          }}
        >
          {section.isExpanded ? strings.seeLess : strings.seeMoreWeeks(Math.max(totalWeeks - section.weeks.length, 0))}
          {section.isExpanded ? <ChevronUp aria-hidden /> : <ChevronDown aria-hidden />}
        </Button>
      )}
    </section>
  )
}

/** The plan's weeks in their groups (this week, up next, completed), each group collapsed to a few weeks. */
export function WeekSections({ sections, ...rest }: Props) {
  return (
    <div className="flex flex-col gap-4">
      {sections.map((section) => (
        <SectionBlock key={section.group} section={section} {...rest} />
      ))}
    </div>
  )
}
