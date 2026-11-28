import { loadBookNames, ReadPresenter, type JsReadRoute, type JsReadState } from 'bibleplanner-shared'

import { LoadingState } from '@/components/LoadingState'
import { usePresenter, useWatch } from '@/bridge/usePresenter'
import { useBookNames } from '@/bridge/useBookNames'
import { ReadContent } from './ReadContent'

/** A Bible chapter over the shared ReadViewModel, through its presenter; the route is its back stack entry's. */
export function ReadScreen({ route }: { route: JsReadRoute }) {
  const presenter = usePresenter(() => new ReadPresenter(route))
  const state = useWatch(presenter, (p, onChange: (state: JsReadState) => void) => p.observeState(onChange))
  const bookNames = useBookNames(loadBookNames)
  // Why: until the presenter's first state there is nothing to draw, nor anything to send events to.
  if (!presenter || !state) return <LoadingState />
  return <ReadContent state={state} bookNames={bookNames} events={presenter} />
}
