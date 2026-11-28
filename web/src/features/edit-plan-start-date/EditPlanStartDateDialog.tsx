import { EditPlanStartDatePresenter, type JsEditPlanStartDate } from 'bibleplanner-shared'

import { usePresenter, useWatch } from '@/bridge/usePresenter'
import { EditPlanStartDateContent } from './EditPlanStartDateContent'

/** The plan start date editor over the shared EditPlanStartDateViewModel, through its presenter. */
export function EditPlanStartDateDialog() {
  const presenter = usePresenter(() => new EditPlanStartDatePresenter())
  const state = useWatch(presenter, (p, onChange: (state: JsEditPlanStartDate | null | undefined) => void) =>
    p.observeState(onChange),
  )
  if (!presenter) return null
  return <EditPlanStartDateContent state={state ?? null} events={presenter} />
}
