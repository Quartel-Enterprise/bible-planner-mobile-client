import { ShareVersePresenter, type JsShareVerseRoute, type JsShareVerseState } from 'bibleplanner-shared'

import { usePresenter, useWatch } from '@/bridge/usePresenter'
import { ShareVerseContent } from './ShareVerseContent'
import { useShareVerseActions } from './useShareVerseActions'

/** The share sheet over the shared ShareVerseViewModel, through its presenter. */
export function ShareVerseDialog({ route }: { route: JsShareVerseRoute }) {
  const presenter = usePresenter(() => new ShareVersePresenter(route))
  const state = useWatch(presenter, (p, onChange: (state: JsShareVerseState) => void) => p.observeState(onChange))
  useShareVerseActions(presenter)
  if (!presenter) return null
  return <ShareVerseContent state={state} events={presenter} />
}
