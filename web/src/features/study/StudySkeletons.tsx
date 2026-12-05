import { LoadingState } from '@/components/LoadingState'
import { SkeletonBlock } from '@/components/SkeletonBlock'

function TextLines() {
  return (
    <div className="flex flex-col gap-2.5">
      <SkeletonBlock className="h-4 w-full" />
      <SkeletonBlock className="h-4 w-full" />
      <SkeletonBlock className="h-4 w-2/3" />
    </div>
  )
}

/** The shapes of the open day study while it loads: its tabs, the overview's lines and the chapters' cards. */
export function DayStudySkeleton() {
  return (
    <div className="flex flex-col gap-5">
      <LoadingState isVisuallyHidden />
      <SkeletonBlock className="h-9 w-full" />
      <TextLines />
      <SkeletonBlock className="h-3 w-24" />
      <SkeletonBlock className="h-28 w-full rounded-xl" />
      <SkeletonBlock className="h-14 w-full rounded-xl" />
    </div>
  )
}

/** The shapes of the open chapter study while it loads: its labels, the lines under them, the outline and the chips. */
export function ChapterStudySkeleton() {
  return (
    <div className="flex flex-col gap-5 pt-3">
      <LoadingState isVisuallyHidden />
      <SkeletonBlock className="h-3 w-20" />
      <TextLines />
      <SkeletonBlock className="h-3 w-24" />
      <TextLines />
      <SkeletonBlock className="h-3 w-24" />
      <SkeletonBlock className="h-40 w-full rounded-xl" />
      <div className="flex flex-wrap gap-2">
        <SkeletonBlock className="h-8 w-20" />
        <SkeletonBlock className="h-8 w-24" />
        <SkeletonBlock className="h-8 w-16" />
      </div>
    </div>
  )
}
