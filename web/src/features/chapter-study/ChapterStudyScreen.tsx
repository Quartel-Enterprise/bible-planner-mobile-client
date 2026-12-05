import {
  ChapterStudyPresenter,
  loadBookNames,
  type JsChapterStudyRoute,
  type JsChapterStudyState,
} from 'bibleplanner-shared'

import { usePresenter, useWatch } from '@/bridge/usePresenter'
import { useBookNames } from '@/bridge/useBookNames'
import { ChapterStudyContent } from './ChapterStudyContent'

/**
 * A chapter's AI study over the shared ChapterStudyViewModel, through its presenter; the route is its back stack
 * entry's. Back pops the stack as the other UIs' top bar does.
 */
export function ChapterStudyScreen({ route, onBack }: { route: JsChapterStudyRoute; onBack: () => void }) {
  const presenter = usePresenter(() => new ChapterStudyPresenter(route))
  const state = useWatch(presenter, (p, onChange: (state: JsChapterStudyState) => void) => p.observeState(onChange))
  const bookNames = useBookNames(loadBookNames)
  return (
    <ChapterStudyContent
      state={presenter && state ? state : null}
      bookNames={bookNames}
      events={presenter}
      onBack={onBack}
    />
  )
}
