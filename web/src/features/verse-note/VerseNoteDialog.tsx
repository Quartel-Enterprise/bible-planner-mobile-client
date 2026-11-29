import { loadBookNames, VerseNotePresenter, type JsVerseNoteRoute, type JsVerseNoteState } from 'bibleplanner-shared'

import { useBookNames } from '@/bridge/useBookNames'
import { usePresenter, useWatch } from '@/bridge/usePresenter'
import { VerseNoteContent } from './VerseNoteContent'

/** The verse note editor over the shared VerseNoteViewModel, through its presenter; the route is its entry's. */
export function VerseNoteDialog({ route }: { route: JsVerseNoteRoute }) {
  const presenter = usePresenter(() => new VerseNotePresenter(route))
  const state = useWatch(presenter, (p, onChange: (state: JsVerseNoteState) => void) => p.observeState(onChange))
  const bookNames = useBookNames(loadBookNames)
  if (!presenter || !state) return null
  return <VerseNoteContent state={state} bookNames={bookNames} events={presenter} />
}
