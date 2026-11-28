import { ChevronRight } from 'lucide-react'
import { useEffect, useId, useRef } from 'react'

import { Badge } from '@/components/ui/badge'
import { Checkbox } from '@/components/ui/checkbox'
import { useLocale, useMessages } from '@/i18n/I18nProvider'
import { cn } from '@/lib/utils'
import { formatPlanDate } from '@/lib/format'
import { readingLabel } from './format'
import type { BookNames, PlanDay, ReadingPlanEvents } from './model'

interface Props {
  weekNumber: number
  day: PlanDay
  isFlashing: boolean
  bookNames: BookNames
  events: ReadingPlanEvents
}

function DateColumn({ day }: { day: PlanDay }) {
  const locale = useLocale()
  const dayOfMonth = formatPlanDate(day.plannedReadDate, locale, { day: 'numeric' })
  if (!dayOfMonth) return null
  const month = formatPlanDate(day.plannedReadDate, locale, { month: 'short' })
  const year = day.shouldShowYear ? formatPlanDate(day.plannedReadDate, locale, { year: 'numeric' }) : null
  const full = formatPlanDate(day.plannedReadDate, locale, { dateStyle: 'long' })
  let color = 'text-foreground'
  if (day.isRead) color = 'text-muted-foreground line-through'
  else if (day.isOverdue) color = 'text-orange-600 dark:text-orange-400'
  else if (day.isActive) color = 'text-primary'
  return (
    <time dateTime={day.plannedReadDate ?? undefined} className={cn('flex w-10 shrink-0 flex-col items-center', color)}>
      <span className="sr-only">{full}</span>
      <span aria-hidden className="text-base leading-tight font-semibold">
        {dayOfMonth}
      </span>
      <span aria-hidden className="text-[0.6875rem] leading-tight">
        {month}
      </span>
      {year && (
        <span aria-hidden className="text-[0.6875rem] leading-tight">
          {year}
        </span>
      )}
    </time>
  )
}

/** One day of a week: its read checkbox, and its planned date and passages, which open the day. */
export function DayRow({ weekNumber, day, isFlashing, bookNames, events }: Props) {
  const { readingPlan: strings } = useMessages()
  const labelId = useId()
  const checkboxRef = useRef<HTMLButtonElement>(null)

  // Why: the jump moved the reader's eyes, so it moves keyboard focus too. ReadingPlanContent ends the flash.
  useEffect(() => {
    if (isFlashing) checkboxRef.current?.focus({ preventScroll: true })
  }, [isFlashing])

  return (
    <li
      className={cn(
        'flex items-center gap-3 rounded-lg px-3 py-2 transition-colors duration-700',
        day.isActive && 'bg-primary/10',
        isFlashing && 'bg-primary/25 duration-150',
      )}
    >
      <Checkbox
        ref={checkboxRef}
        className={cn('size-5', day.isAccented && !day.isRead && 'border-primary')}
        checked={day.isRead}
        aria-label={strings.dayRead(day.globalIndex)}
        aria-describedby={labelId}
        onCheckedChange={() => {
          events.handleDayReadClick(weekNumber, day.number)
        }}
      />
      <button
        type="button"
        className="-my-1 flex min-w-0 flex-1 items-center gap-3 rounded-md py-1 text-left outline-none focus-visible:ring-[3px] focus-visible:ring-ring/50"
        onClick={() => {
          events.handleDayClick(weekNumber, day.number)
        }}
      >
        <DateColumn day={day} />
        <span id={labelId} className="flex min-w-0 flex-1 flex-col gap-0.5">
          <span className="flex flex-wrap items-center gap-1.5">
            <span className={cn('font-medium', day.isRead && 'text-muted-foreground line-through')}>
              {strings.dayNumber(day.globalIndex)}
            </span>
            {day.isToday && !day.isRead ? (
              <Badge>{strings.todayBadge}</Badge>
            ) : (
              day.isOverdue && (
                <Badge variant="outline" className="border-orange-600/40 text-orange-700 dark:text-orange-300">
                  {strings.chipOverdue}
                </Badge>
              )
            )}
          </span>
          <span className={cn('text-sm text-muted-foreground', day.isRead && 'line-through')}>
            {readingLabel(day.passages, bookNames)}
          </span>
        </span>
        <ChevronRight aria-hidden className="size-4 shrink-0 text-muted-foreground" />
      </button>
    </li>
  )
}
