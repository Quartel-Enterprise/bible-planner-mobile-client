import { ShareVersePresenter, type JsShareVerseRoute, type JsShareVerseState } from 'bibleplanner-shared'

import { usePresenter, useWatch } from '@/bridge/usePresenter'
import { ShareVerseImageContent } from './ShareVerseImageContent'
import { useShareVerseActions } from './useShareVerseActions'

/** The image composer over the shared ShareVerseViewModel, through its presenter. */
export function ShareVerseImageDialog({ route }: { route: JsShareVerseRoute }) {
  const presenter = usePresenter(() => new ShareVersePresenter(route))
  const state = useWatch(presenter, (p, onChange: (state: JsShareVerseState) => void) => p.observeState(onChange))
  useShareVerseActions(presenter)
  if (!presenter) return null
  return <ShareVerseImageContent state={state} events={presenter} />
}
