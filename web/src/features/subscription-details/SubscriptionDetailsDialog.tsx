import { SubscriptionDetailsPresenter, type JsSubscriptionDetailsState } from 'bibleplanner-shared'

import { usePresenter, useWatch } from '@/bridge/usePresenter'
import { SubscriptionDetailsContent } from './SubscriptionDetailsContent'

/** The subscription details over the shared SubscriptionDetailsViewModel, through its presenter. */
export function SubscriptionDetailsDialog() {
  const presenter = usePresenter(() => new SubscriptionDetailsPresenter())
  const state = useWatch(presenter, (p, onChange: (state: JsSubscriptionDetailsState) => void) =>
    p.observeState(onChange),
  )
  if (!presenter) return null
  return <SubscriptionDetailsContent state={state} events={presenter} />
}
