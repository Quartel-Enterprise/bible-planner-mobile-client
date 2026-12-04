import type { ReactNode } from 'react'

import { LoadingState } from '@/components/LoadingState'

interface Props {
  /** The plan order, today's reading and the progress. */
  overview: ReactNode
  weeks: ReactNode
  /** Whether a part of the tab is still a skeleton, which a screen reader hears as loading. */
  isLoading: boolean
}

/**
 * The Plans tab's two parts: the overview above the weeks, or beside them on the desktop, where it stays in view while
 * the weeks scroll. The loaded tab and its skeleton share it, so nothing moves when the plan arrives.
 */
export function PlanLayout({ overview, weeks, isLoading }: Props) {
  return (
    // Why: one column that may shrink under its content, or a long order label would widen the whole tab on a phone.
    <div className="grid grid-cols-[minmax(0,1fr)] gap-4 lg:grid-cols-[26rem_minmax(0,1fr)] lg:items-start lg:gap-6">
      {isLoading && <LoadingState isVisuallyHidden />}
      <div className="flex flex-col gap-4 lg:sticky lg:top-[calc(var(--header-height,4rem)+1.5rem)]">{overview}</div>
      {weeks}
    </div>
  )
}
