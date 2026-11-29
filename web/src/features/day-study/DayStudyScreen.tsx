import { DayStudyPresenter, type JsDayStudyRoute, type JsDayStudyState, type JsStudyMessage } from 'bibleplanner-shared'
import { useCallback, useRef, useState } from 'react'

import { LoadingState } from '@/components/LoadingState'
import { Snackbar, type SnackbarMessage } from '@/components/Snackbar'
import { useAction, usePresenter, useWatch } from '@/bridge/usePresenter'
import { studyMessageText } from '@/features/study/format'
import { useMessages } from '@/i18n/I18nProvider'
import { DayStudyContent } from './DayStudyContent'

/**
 * A reading plan day's AI study over the shared DayStudyRouteViewModel, through its presenter; the route is its back
 * stack entry's. Its notices (the free analyses ran out, others still generating) show in a snackbar.
 */
export function DayStudyScreen({ route, onBack }: { route: JsDayStudyRoute; onBack: () => void }) {
  const { study: strings } = useMessages()
  const presenter = usePresenter(() => new DayStudyPresenter(route))
  const state = useWatch(presenter, (p, onChange: (state: JsDayStudyState) => void) => p.observeState(onChange))
  const [message, setMessage] = useState<SnackbarMessage | null>(null)
  const lastMessageId = useRef(0)
  const dismissMessage = useCallback(() => {
    setMessage(null)
  }, [])
  useAction<DayStudyPresenter, JsStudyMessage>(
    presenter,
    (p, onMessage) => p.observeMessage(onMessage),
    (studyMessage) => {
      const text = studyMessageText(studyMessage, strings)
      if (text === null) return
      lastMessageId.current += 1
      setMessage({ id: lastMessageId.current, text })
    },
  )
  // Why: until the presenter's first state there is nothing to draw, nor anything to send events to.
  if (!presenter || !state) return <LoadingState />
  return (
    <>
      <DayStudyContent state={state} events={presenter} onBack={onBack} />
      <Snackbar message={message} dismissLabel={strings.ok} onDismiss={dismissMessage} />
    </>
  )
}
