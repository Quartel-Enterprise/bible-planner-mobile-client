import { StudySuggestionPresenter, type JsStudySuggestionState } from 'bibleplanner-shared'
import { useCallback, useRef, useState } from 'react'

import { Snackbar, type SnackbarMessage } from '@/components/Snackbar'
import { useAction, usePresenter, useWatch } from '@/bridge/usePresenter'
import { useMessages } from '@/i18n/I18nProvider'
import { StudySuggestionContent } from './StudySuggestionContent'
import { studySuggestionMessageText } from './format'

/** The study suggestion sheet over the shared StudySuggestionViewModel, through its presenter, with its snackbar. */
export function StudySuggestionDialog() {
  const { studySuggestion: strings } = useMessages()
  const presenter = usePresenter(() => new StudySuggestionPresenter())
  const state = useWatch(presenter, (p, onChange: (state: JsStudySuggestionState) => void) => p.observeState(onChange))
  const [message, setMessage] = useState<SnackbarMessage | null>(null)
  const lastMessageId = useRef(0)
  const dismissMessage = useCallback(() => {
    setMessage(null)
  }, [])
  useAction<StudySuggestionPresenter, string>(
    presenter,
    (p, onMessage) => p.observeMessage(onMessage),
    (key) => {
      const text = studySuggestionMessageText(key, strings)
      if (text === null) return
      lastMessageId.current += 1
      setMessage({ id: lastMessageId.current, text })
    },
  )
  if (!presenter) return null
  return (
    <StudySuggestionContent state={state} events={presenter}>
      <Snackbar message={message} dismissLabel={strings.ok} onDismiss={dismissMessage} />
    </StudySuggestionContent>
  )
}
