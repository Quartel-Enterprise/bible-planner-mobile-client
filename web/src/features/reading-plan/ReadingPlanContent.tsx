import { useEffect } from 'react'

import { scrollBehavior } from '@/lib/utils'
import { PlanHeroCard } from './PlanHeroCard'
import { PlanOrderSwitch } from './PlanOrderSwitch'
import { PlanProgressCard } from './PlanProgressCard'
import { PlanLoadingStatus, PlanOverviewSkeleton, PlanWeeksSkeleton, ReadingPlanSkeleton } from './PlanSkeleton'
import { weekElementId } from './format'
import { WeekSections } from './WeekSections'
import type { BookNames, ReadingPlanEvents, ReadingPlanState } from './model'

/*
 * Why: the ViewModel asks for a scroll by setting scrollToWeekNumber and waits for OnScrollToWeekCompleted to clear
 * it. The first load's automatic scroll is skipped, as on the one-column SwiftUI screen, so today's reading at the
 * top stays in view; the week it picked is already expanded.
 */
function useScrollToWeek(state: ReadingPlanState | null, events: ReadingPlanEvents) {
  const weekNumber = state?.scrollToWeekNumber ?? 0
  const isAutomatic = state?.scrollToWeekIsAutomatic ?? false
  const isLoaded = state?.loaded != null
  useEffect(() => {
    if (weekNumber <= 0 || !isLoaded) return
    if (!isAutomatic) {
      document.getElementById(weekElementId(weekNumber))?.scrollIntoView({
        behavior: scrollBehavior(),
        block: 'start',
      })
    }
    events.handleScrollToWeekCompleted()
  }, [weekNumber, isAutomatic, isLoaded, events])
}

/** How long a day the hero's "skip to today" jumped to stays highlighted, as on the other UIs. */
export const FLASH_DURATION_MS = 1200

/*
 * Why: the screen, not the flashed row, times the flash: the row unmounts when its week collapses or the plan
 * switches, and the ViewModel would then keep the flash target set forever.
 */
function useFlashTimeout(state: ReadingPlanState | null, events: ReadingPlanEvents) {
  const flashTarget = state?.loaded?.flashTargetGlobalIndex ?? 0
  useEffect(() => {
    if (flashTarget === 0) return
    const timeout = window.setTimeout(() => {
      events.handleFlashCompleted()
    }, FLASH_DURATION_MS)
    return () => {
      window.clearTimeout(timeout)
    }
  }, [flashTarget, events])
}

interface Props {
  /** null until the presenter's first state. */
  state: ReadingPlanState | null
  bookNames: BookNames
  events: ReadingPlanEvents
}

/**
 * The Plans tab: the plan order, today's reading and the plan's progress beside (or, narrow, above) its weeks. It only
 * draws the state and sends events; ReadingPlanScreen connects it to the shared ViewModel.
 */
export function ReadingPlanContent({ state, bookNames, events }: Props) {
  useScrollToWeek(state, events)
  useFlashTimeout(state, events)
  if (!state) return <ReadingPlanSkeleton />
  const loaded = state.loaded
  return (
    <div className="grid gap-4 lg:grid-cols-[26rem_minmax(0,1fr)] lg:items-start lg:gap-6">
      {!loaded && <PlanLoadingStatus />}
      <div className="flex flex-col gap-4 lg:sticky lg:top-[calc(var(--header-height,4rem)+1.5rem)]">
        <div className="w-fit max-w-full">
          <PlanOrderSwitch
            plan={state.plan}
            onPlanChange={(plan) => {
              events.handlePlanClick(plan)
            }}
          />
        </div>
        {loaded ? (
          <>
            <PlanHeroCard status={loaded.status} bookNames={bookNames} events={events} />
            <PlanProgressCard loaded={loaded} bookNames={bookNames} />
          </>
        ) : (
          <PlanOverviewSkeleton />
        )}
      </div>
      {loaded ? (
        <WeekSections
          sections={loaded.sections}
          isBehind={loaded.status.mode === 'behind'}
          flashTargetGlobalIndex={loaded.flashTargetGlobalIndex}
          bookNames={bookNames}
          events={events}
        />
      ) : (
        <PlanWeeksSkeleton />
      )}
    </div>
  )
}
