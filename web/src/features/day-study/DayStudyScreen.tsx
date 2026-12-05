import { DayStudyPresenter, type JsDayStudyRoute, type JsDayStudyState, type JsStudyMessage } from 'bibleplanner-shared'

import { Snackbar } from '@/components/Snackbar'
import { useAction, usePresenter, useWatch } from '@/bridge/usePresenter'
import { studyMessageText } from '@/features/study/format'
import { StudyPage } from '@/features/study/StudyPage'
import { DayStudySkeleton } from '@/features/study/StudySkeletons'
import { useMessages } from '@/i18n/I18nProvider'
import { useSnackbarMessage } from '@/lib/useSnackbarMessage'
import { DayStudyContent } from './DayStudyContent'

/**
 * A reading plan day's AI study over the shared DayStudyRouteViewModel, through its presenter; the route is its back
 * stack entry's. Its notices (the free analyses ran out, others still generating) show in a snackbar.
 */
export function DayStudyScreen({ route, onBack }: { route: JsDayStudyRoute; onBack: () => void }) {
  const { study: strings } = useMessages()
  const presenter = usePresenter(() => new DayStudyPresenter(route))
  const state = useWatch(presenter, (p, onChange: (state: JsDayStudyState) => void) => p.observeState(onChange))
  const [message, showMessage, dismissMessage] = useSnackbarMessage()
  useAction<DayStudyPresenter, JsStudyMessage>(
    presenter,
    (p, onMessage) => p.observeMessage(onMessage),
    (studyMessage) => {
      const text = studyMessageText(studyMessage, strings)
      if (text !== null) showMessage(text)
    },
  )
  // Why: until the presenter's first state there is no study to draw, nor anything to send events to.
  if (!presenter || !state) {
    return (
      <StudyPage title={strings.dayTitle} subtitle={null} onBack={onBack}>
        <DayStudySkeleton />
      </StudyPage>
    )
  }
  return (
    <>
      <DayStudyContent state={state} events={presenter} onBack={onBack} />
      <Snackbar message={message} dismissLabel={strings.ok} onDismiss={dismissMessage} />
    </>
  )
}
