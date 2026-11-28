import { BibleVersionPresenter, type JsBibleVersionsState } from 'bibleplanner-shared'

import { usePresenter, useWatch } from '@/bridge/usePresenter'
import { BibleVersionContent } from './BibleVersionContent'

/** The Bible version sheet over the shared BibleVersionViewModel, through its presenter. */
export function BibleVersionDialog() {
  const presenter = usePresenter(() => new BibleVersionPresenter())
  const state = useWatch(presenter, (p, onChange: (state: JsBibleVersionsState) => void) => p.observeState(onChange))
  if (!presenter) return null
  return <BibleVersionContent state={state} events={presenter} />
}
