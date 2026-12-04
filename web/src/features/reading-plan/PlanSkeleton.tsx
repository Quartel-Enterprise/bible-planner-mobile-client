import { SkeletonBlock } from '@/components/SkeletonBlock'
import { PlanLayout } from './PlanLayout'

/** The placeholders of today's reading and the plan's progress, under the plan order. */
export function PlanOverviewSkeleton() {
  return (
    <div className="flex flex-col gap-4">
      <SkeletonBlock className="h-[180px]" />
      <SkeletonBlock className="h-[200px]" />
    </div>
  )
}

/** The placeholders of a group's title and its weeks. */
export function PlanWeeksSkeleton() {
  return (
    <div className="flex flex-col gap-4">
      <SkeletonBlock className="mt-1 h-3 w-24" />
      <SkeletonBlock className="h-[300px]" />
      <SkeletonBlock className="h-16" />
    </div>
  )
}

/** The whole Plans tab while nothing of it is known yet, the plan order included. */
export function ReadingPlanSkeleton() {
  return (
    <PlanLayout
      overview={
        <>
          <SkeletonBlock className="h-9 w-72 max-w-full" />
          <PlanOverviewSkeleton />
        </>
      }
      weeks={<PlanWeeksSkeleton />}
      isLoading
    />
  )
}
