import { Skeleton } from '@/components/ui/skeleton'
import { useMessages } from '@/i18n/I18nProvider'
import { cn } from '@/lib/utils'

const block = 'rounded-lg motion-reduce:animate-none'

/** The placeholders of today's reading and the plan's progress, under the plan order. */
export function PlanOverviewSkeleton() {
  return (
    <div aria-hidden className="flex flex-col gap-4">
      <Skeleton className={cn(block, 'h-[180px]')} />
      <Skeleton className={cn(block, 'h-[200px]')} />
    </div>
  )
}

/** The placeholders of a group's title and its weeks. */
export function PlanWeeksSkeleton() {
  return (
    <div aria-hidden className="flex flex-col gap-4">
      <Skeleton className={cn(block, 'mt-1 h-3 w-24')} />
      <Skeleton className={cn(block, 'h-[300px]')} />
      <Skeleton className={cn(block, 'h-16')} />
    </div>
  )
}

/** What loading says to a screen reader, since the placeholders are only shapes. */
export function PlanLoadingStatus() {
  const strings = useMessages()
  return (
    <p role="status" className="sr-only">
      {strings.loading}
    </p>
  )
}

/** The whole Plans tab while nothing of it is known yet, the plan order included. */
export function ReadingPlanSkeleton() {
  return (
    <div className="grid gap-4 lg:grid-cols-[26rem_minmax(0,1fr)] lg:items-start lg:gap-6">
      <PlanLoadingStatus />
      <div className="flex flex-col gap-4">
        <Skeleton aria-hidden className={cn(block, 'h-9 w-72 max-w-full')} />
        <PlanOverviewSkeleton />
      </div>
      <PlanWeeksSkeleton />
    </div>
  )
}
