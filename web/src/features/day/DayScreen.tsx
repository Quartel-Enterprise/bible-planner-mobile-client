import {
  DayPresenter,
  loadBookNames,
  type JsDayLoaded,
  type JsDayMessage,
  type JsDayRoute,
  type JsDayStudyCard,
  type JsStudyMessage,
} from 'bibleplanner-shared'
import { useRef } from 'react'

import { LoadingState } from '@/components/LoadingState'
import { Snackbar } from '@/components/Snackbar'
import { useAction, usePresenter, useWatch } from '@/bridge/usePresenter'
import { useBookNames } from '@/bridge/useBookNames'
import { studyMessageText } from '@/features/study/format'
import { useMessages } from '@/i18n/I18nProvider'
import { useSnackbarMessage } from '@/lib/useSnackbarMessage'
import { DayContent } from './DayContent'
import { messageText } from './format'

/**
 * A reading plan day over the shared DayViewModel, through its presenter, which also holds the day study card's
 * ViewModel; the route is its back stack entry's. The day's notices and the card's show in one snackbar.
 */
export function DayScreen({ route }: { route: JsDayRoute }) {
  const strings = useMessages()
  const presenter = usePresenter(() => new DayPresenter(route))
  const state = useWatch(presenter, (p, onChange: (state: JsDayLoaded | null | undefined) => void) =>
    p.observeState(onChange),
  )
  const studyCard = useWatch(presenter, (p, onChange: (card: JsDayStudyCard) => void) => p.observeStudyCard(onChange))
  const bookNames = useBookNames(loadBookNames)
  const notesRef = useRef<HTMLTextAreaElement>(null)
  const [message, showMessage, dismissMessage] = useSnackbarMessage()
  useAction<DayPresenter, JsDayMessage>(
    presenter,
    (p, onMessage) => p.observeMessage(onMessage),
    (dayMessage) => {
      const text = messageText(dayMessage, strings.day)
      if (text === null) return
      showMessage(text)
    },
  )
  useAction<DayPresenter, JsStudyMessage>(
    presenter,
    (p, onMessage) => p.observeStudyMessage(onMessage),
    (studyMessage) => {
      const text = studyMessageText(studyMessage, strings.study)
      if (text !== null) showMessage(text)
    },
  )
  useAction(
    presenter,
    (p, onClearFocus) => p.observeClearFocus(onClearFocus),
    () => {
      notesRef.current?.blur()
    },
  )
  // Why: until the presenter exists there is nothing to send events to, and no state to draw anyway.
  if (!presenter) return <LoadingState />
  return (
    <>
      <DayContent
        state={state ?? null}
        studyCard={studyCard}
        bookNames={bookNames}
        events={presenter}
        notesRef={notesRef}
      />
      <Snackbar message={message} dismissLabel={strings.day.ok} onDismiss={dismissMessage} />
    </>
  )
}
