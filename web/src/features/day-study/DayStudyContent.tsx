import { useEffect } from 'react'

import { StudyPage } from '@/features/study/StudyPage'
import { DayStudySkeleton } from '@/features/study/StudySkeletons'
import { StudyErrorState, StudyGeneratingState, StudyHeroState } from '@/features/study/StudyStates'
import { useMessages } from '@/i18n/I18nProvider'
import { useOnce } from '@/lib/useOnce'
import { DayStudyTabs } from './DayStudyTabs'
import type { DayStudyEvents, DayStudyState } from './model'

function DayStudyBody({ state, events }: { state: DayStudyState; events: DayStudyEvents }) {
  const { study: strings } = useMessages()
  if (state.content === 'generating') {
    return (
      <StudyGeneratingState
        subtitle={strings.dayGeneratingSubtitle}
        phases={strings.dayPhases}
        currentPhaseIndex={state.currentPhaseIndex}
      />
    )
  }
  if (state.content === 'loaded' && state.study) return <DayStudyTabs study={state.study} events={events} />
  if (state.content === 'failed') {
    return (
      <StudyErrorState
        isOffline={state.isOffline}
        onRetry={() => {
          events.handleRetryClick()
        }}
      />
    )
  }
  if (state.content === 'hero' && state.hero) {
    return (
      <StudyHeroState
        hero={state.hero}
        title={strings.dayTitle}
        hints={strings.dayHints}
        onClick={() => {
          events.handleCardClick()
        }}
      />
    )
  }
  return <DayStudySkeleton />
}

/**
 * A reading plan day's AI study, inside the app's frame: before it exists, a hero with the free quota or Pro badge and
 * its lock; while the AI writes it, each phase; a failed generation with a retry; then its summary, context and
 * questions tabs. A study generated earlier opens on its own, through the same click the other UIs send for it.
 */
export function DayStudyContent({
  state,
  events,
  onBack,
}: {
  /** null until the presenter's first state, when the page shows the open study's shapes. */
  state: DayStudyState | null
  /** null until the presenter exists, when there is nothing to send events to. */
  events: DayStudyEvents | null
  onBack: () => void
}) {
  const { study: strings } = useMessages()
  const once = useOnce()
  const shouldAutoOpen = state?.shouldAutoOpen ?? false
  useEffect(() => {
    if (shouldAutoOpen) events?.handleCardClick()
  }, [shouldAutoOpen, events])
  return (
    <StudyPage
      title={strings.dayTitle}
      subtitle={state?.passageLabel}
      onBack={() => {
        once(onBack)
      }}
    >
      {state && events ? <DayStudyBody state={state} events={events} /> : <DayStudySkeleton />}
    </StudyPage>
  )
}
