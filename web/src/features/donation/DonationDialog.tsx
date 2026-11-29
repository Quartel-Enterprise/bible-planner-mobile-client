import { DonationPresenter, type JsDonationState } from 'bibleplanner-shared'

import { useAction, usePresenter, useWatch } from '@/bridge/usePresenter'
import { copyText, openExternalLink } from '@/lib/links'
import { DonationContent } from './DonationContent'

/*
 * The donation sheet over the shared DonationViewModel, through its presenter; GitHub Sponsors opens in a new tab. The
 * sheet copies an address itself, within the click, so it doesn't watch the ViewModel's copy action.
 */
export function DonationDialog() {
  const presenter = usePresenter(() => new DonationPresenter())
  const state = useWatch(presenter, (p, onChange: (state: JsDonationState) => void) => p.observeState(onChange))
  useAction<DonationPresenter, string>(presenter, (p, onOpenUrl) => p.observeOpenUrl(onOpenUrl), openExternalLink)
  if (!presenter) return null
  return <DonationContent state={state} events={presenter} copy={copyText} />
}
