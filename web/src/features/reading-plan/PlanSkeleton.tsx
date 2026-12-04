import { Skeleton } from '@/components/ui/skeleton'
import { cn } from '@/lib/utils'
import { PlanLayout } from './PlanLayout'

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

/** The whole Plans tab while nothing of it is known yet, the plan order included. */
export function ReadingPlanSkeleton() {
  return (
    <PlanLayout
      overview={
        <>
          <Skeleton aria-hidden className={cn(block, 'h-9 w-72 max-w-full')} />
          <PlanOverviewSkeleton />
        </>
      }
      weeks={<PlanWeeksSkeleton />}
      isLoading
    />
  )
}
