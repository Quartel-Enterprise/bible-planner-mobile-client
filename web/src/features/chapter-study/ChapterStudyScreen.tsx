import {
  ChapterStudyPresenter,
  loadBookNames,
  type JsChapterStudyRoute,
  type JsChapterStudyState,
} from 'bibleplanner-shared'

import { usePresenter, useWatch } from '@/bridge/usePresenter'
import { useBookNames } from '@/bridge/useBookNames'
import { StudyPage } from '@/features/study/StudyPage'
import { ChapterStudySkeleton } from '@/features/study/StudySkeletons'
import { useMessages } from '@/i18n/I18nProvider'
import { ChapterStudyContent } from './ChapterStudyContent'

/**
 * A chapter's AI study over the shared ChapterStudyViewModel, through its presenter; the route is its back stack
 * entry's. Back pops the stack as the other UIs' top bar does.
 */
export function ChapterStudyScreen({ route, onBack }: { route: JsChapterStudyRoute; onBack: () => void }) {
  const presenter = usePresenter(() => new ChapterStudyPresenter(route))
  const state = useWatch(presenter, (p, onChange: (state: JsChapterStudyState) => void) => p.observeState(onChange))
  const bookNames = useBookNames(loadBookNames)
  const { study: strings } = useMessages()
  // Why: until the presenter's first state there is no study to draw, nor anything to send events to.
  if (!presenter || !state) {
    return (
      <StudyPage title={strings.chapterTitle} subtitle={null} onBack={onBack}>
        <ChapterStudySkeleton />
      </StudyPage>
    )
  }
  return <ChapterStudyContent state={state} bookNames={bookNames} events={presenter} onBack={onBack} />
}
