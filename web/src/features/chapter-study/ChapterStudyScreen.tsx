import {
  ChapterStudyPresenter,
  loadBookNames,
  type JsChapterStudyRoute,
  type JsChapterStudyState,
} from 'bibleplanner-shared'

import { LoadingState } from '@/components/LoadingState'
import { usePresenter, useWatch } from '@/bridge/usePresenter'
import { useBookNames } from '@/bridge/useBookNames'
import { useMessages } from '@/i18n/I18nProvider'
import { useScreenLabel } from '@/navigation/screenPath'
import { ChapterStudyContent } from './ChapterStudyContent'

/**
 * A chapter's AI study over the shared ChapterStudyViewModel, through its presenter; the route is its back stack
 * entry's. Back pops the stack as the other UIs' top bar does.
 */
export function ChapterStudyScreen({ route, onBack }: { route: JsChapterStudyRoute; onBack: () => void }) {
  const presenter = usePresenter(() => new ChapterStudyPresenter(route))
  const state = useWatch(presenter, (p, onChange: (state: JsChapterStudyState) => void) => p.observeState(onChange))
  const bookNames = useBookNames(loadBookNames)
  // Why: the reader a cross reference opens over the study names it as where it came from.
  useScreenLabel(useMessages().study.chapterTitle)
  // Why: until the presenter's first state there is nothing to draw, nor anything to send events to.
  if (!presenter || !state) return <LoadingState />
  return <ChapterStudyContent state={state} bookNames={bookNames} events={presenter} onBack={onBack} />
}
