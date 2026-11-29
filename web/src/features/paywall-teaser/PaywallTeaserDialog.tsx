import { PaywallTeaserPresenter, type JsPaywallTeaserRoute } from 'bibleplanner-shared'

import { usePresenter } from '@/bridge/usePresenter'
import { PaywallTeaserContent } from './PaywallTeaserContent'

/** The paywall teaser over the shared PaywallTeaserViewModel, through its presenter. */
export function PaywallTeaserDialog({ route }: { route: JsPaywallTeaserRoute }) {
  const presenter = usePresenter(() => new PaywallTeaserPresenter(route))
  if (!presenter) return null
  return <PaywallTeaserContent reason={presenter.reason} events={presenter} />
}
