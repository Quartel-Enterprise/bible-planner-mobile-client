import { LoadingState } from '@/components/LoadingState'
import { SkeletonBlock } from '@/components/SkeletonBlock'

/** The shapes of the day's title and cards while the day loads. */
export function DaySkeleton() {
  return (
    <>
      <LoadingState isVisuallyHidden />
      <div className="flex flex-col gap-2">
        <SkeletonBlock className="h-4 w-20" />
        <SkeletonBlock className="h-9 w-32" />
        <SkeletonBlock className="h-4 w-44" />
      </div>
      <div className="grid gap-4 md:gap-6 lg:grid-cols-[minmax(0,2fr)_minmax(0,1fr)] lg:items-start">
        <SkeletonBlock className="h-16 lg:order-last" />
        <SkeletonBlock className="h-52" />
      </div>
    </>
  )
}
