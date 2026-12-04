import { ReadingPlanPresenter, loadBookNames, type JsReadingPlanState } from 'bibleplanner-shared'

import { usePresenter, useWatch } from '@/bridge/usePresenter'
import { useBookNames } from '@/bridge/useBookNames'
import { ReadingPlanContent } from './ReadingPlanContent'
import { ReadingPlanSkeleton } from './PlanSkeleton'

/** The Plans tab over the shared ReadingPlanViewModel, through its presenter. */
export function ReadingPlanScreen() {
  const presenter = usePresenter(() => new ReadingPlanPresenter())
  const state = useWatch(presenter, (p, onChange: (state: JsReadingPlanState) => void) => p.observeState(onChange))
  const bookNames = useBookNames(loadBookNames)
  // Why: until the presenter exists there is nothing to send events to, and no state to draw anyway.
  if (!presenter) return <ReadingPlanSkeleton />
  return <ReadingPlanContent state={state} bookNames={bookNames} events={presenter} />
}
