import { Clock, Flame } from 'lucide-react'
import { useId } from 'react'

import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Progress } from '@/components/ui/progress'
import { useLocale, useMessages } from '@/i18n/I18nProvider'
import { formatProgress, motivationText } from './format'
import type { BookNames, ReadingPlanLoaded } from './model'

/** How much of the plan is read, the streak or the lapse, and a line of motivation. */
export function PlanProgressCard({ loaded, bookNames }: { loaded: ReadingPlanLoaded; bookNames: BookNames }) {
  const { readingPlan: strings } = useMessages()
  const locale = useLocale()
  const titleId = useId()
  const { status } = loaded
  const percent = formatProgress(loaded.progress, locale)
  const remaining = Math.max(loaded.totalDaysCount - loaded.readDaysCount, 0)
  const daysSinceLastRead = status.daysSinceLastRead
  return (
    <Card aria-labelledby={titleId} role="region" className="gap-2.5 py-5">
      <CardHeader className="px-5">
        <CardTitle id={titleId} className="leading-6">
          {strings.progressTitle}
        </CardTitle>
      </CardHeader>
      <CardContent className="flex flex-col gap-2.5 px-5">
        <div className="flex items-baseline justify-between gap-2">
          <span className="text-3xl font-semibold tracking-tight tabular-nums">{percent}</span>
          <span className="text-sm text-muted-foreground">
            {strings.progressDaysCompleted(loaded.readDaysCount, loaded.totalDaysCount)}
          </span>
        </div>
        <Progress
          className="mt-2"
          value={Math.min(Math.max(loaded.progress, 0), 100)}
          aria-label={strings.progressTitle}
          aria-valuetext={percent}
        />
        <div className="flex flex-wrap justify-between gap-2 text-sm text-muted-foreground">
          <p>{strings.progressDaysRemaining(remaining)}</p>
          {status.mode === 'behind' && daysSinceLastRead != null ? (
            <p className="flex items-center gap-1.5 [&_svg]:size-4">
              <Clock aria-hidden />
              {strings.noReadForDays(daysSinceLastRead)}
            </p>
          ) : (
            status.shownStreakDays > 0 && (
              <p className="flex items-center gap-1.5 [&_svg]:size-4">
                <Flame aria-hidden />
                {strings.streakDays(status.shownStreakDays)}
              </p>
            )
          )}
        </div>
        <p className="text-sm text-muted-foreground">{motivationText(loaded.motivation, strings, bookNames)}</p>
      </CardContent>
    </Card>
  )
}
