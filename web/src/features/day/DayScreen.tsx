import { DayPresenter, loadBookNames, type JsDayLoaded, type JsDayMessage, type JsDayRoute } from 'bibleplanner-shared'
import { useCallback, useRef, useState } from 'react'

import { LoadingState } from '@/components/LoadingState'
import { Snackbar, type SnackbarMessage } from '@/components/Snackbar'
import { useAction, usePresenter, useWatch } from '@/bridge/usePresenter'
import { useBookNames } from '@/bridge/useBookNames'
import { useMessages } from '@/i18n/I18nProvider'
import { DayContent } from './DayContent'
import { messageText } from './format'

/** A reading plan day over the shared DayViewModel, through its presenter; the route is its back stack entry's. */
export function DayScreen({ route }: { route: JsDayRoute }) {
  const strings = useMessages()
  const presenter = usePresenter(() => new DayPresenter(route))
  const state = useWatch(presenter, (p, onChange: (state: JsDayLoaded | null | undefined) => void) =>
    p.observeState(onChange),
  )
  const bookNames = useBookNames(loadBookNames)
  const notesRef = useRef<HTMLTextAreaElement>(null)
  const [message, setMessage] = useState<SnackbarMessage | null>(null)
  const lastMessageId = useRef(0)
  const dismissMessage = useCallback(() => {
    setMessage(null)
  }, [])
  useAction<DayPresenter, JsDayMessage>(
    presenter,
    (p, onMessage) => p.observeMessage(onMessage),
    (dayMessage) => {
      const text = messageText(dayMessage, strings.day)
      if (text === null) return
      lastMessageId.current += 1
      setMessage({ id: lastMessageId.current, text })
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
      <DayContent state={state ?? null} bookNames={bookNames} events={presenter} notesRef={notesRef} />
      <Snackbar message={message} dismissLabel={strings.day.ok} onDismiss={dismissMessage} />
    </>
  )
}
