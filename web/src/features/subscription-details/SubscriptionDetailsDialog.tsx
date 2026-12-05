import { SubscriptionDetailsPresenter, type JsSubscriptionDetailsState } from 'bibleplanner-shared'

import { useAction, usePresenter, useWatch } from '@/bridge/usePresenter'
import { openExternalLink } from '@/lib/links'
import { SubscriptionDetailsContent } from './SubscriptionDetailsContent'

/**
 * The subscription details over the shared SubscriptionDetailsViewModel, through its presenter. The store's page the
 * ViewModel hands over for "Manage subscription" opens in a new tab.
 */
export function SubscriptionDetailsDialog() {
  const presenter = usePresenter(() => new SubscriptionDetailsPresenter())
  const state = useWatch(presenter, (p, onChange: (state: JsSubscriptionDetailsState) => void) =>
    p.observeState(onChange),
  )
  useAction<SubscriptionDetailsPresenter, string>(
    presenter,
    (p, onOpenLink) => p.observeOpenLink(onOpenLink),
    openExternalLink,
  )
  if (!presenter) return null
  return <SubscriptionDetailsContent state={state} events={presenter} />
}
