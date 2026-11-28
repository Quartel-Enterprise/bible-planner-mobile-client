import { ReadingPlanPresenter, loadBookNames, type JsReadingPlanState } from 'bibleplanner-shared'

import { usePresenter, useWatch } from '@/bridge/usePresenter'
import { useBookNames } from '@/bridge/useBookNames'
import { ReadingPlanContent } from './ReadingPlanContent'

/** The Plans tab over the shared ReadingPlanViewModel, through its presenter. */
export function ReadingPlanScreen() {
  const presenter = usePresenter(() => new ReadingPlanPresenter())
  const state = useWatch(presenter, (p, onChange: (state: JsReadingPlanState) => void) => p.observeState(onChange))
  const bookNames = useBookNames(loadBookNames)
  if (!presenter) return <ReadingPlanContent state={null} bookNames={bookNames} events={noEvents} />
  return <ReadingPlanContent state={state} bookNames={bookNames} events={presenter} />
}

const ignore = () => undefined

/** Before the presenter exists nothing is drawn that sends an event, but the content still needs a target. */
const noEvents = {
  handlePlanClick: ignore,
  handleWeekExpandClick: ignore,
  handleDayReadClick: ignore,
  handleToggleUpcomingExpanded: ignore,
  handleToggleCompletedExpanded: ignore,
  handleSkipToTodayClick: ignore,
  handleScrollToWeekCompleted: ignore,
  handleFlashCompleted: ignore,
}
