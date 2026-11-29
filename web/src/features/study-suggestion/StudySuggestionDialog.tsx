import { StudySuggestionPresenter, type JsStudySuggestionState } from 'bibleplanner-shared'

import { Snackbar } from '@/components/Snackbar'
import { useAction, usePresenter, useWatch } from '@/bridge/usePresenter'
import { useMessages } from '@/i18n/I18nProvider'
import { useSnackbarMessage } from '@/lib/useSnackbarMessage'
import { StudySuggestionContent } from './StudySuggestionContent'
import { studySuggestionMessageText } from './format'

/** The study suggestion sheet over the shared StudySuggestionViewModel, through its presenter, with its snackbar. */
export function StudySuggestionDialog() {
  const { studySuggestion: strings } = useMessages()
  const presenter = usePresenter(() => new StudySuggestionPresenter())
  const state = useWatch(presenter, (p, onChange: (state: JsStudySuggestionState) => void) => p.observeState(onChange))
  const [message, showMessage, dismissMessage] = useSnackbarMessage()
  useAction<StudySuggestionPresenter, string>(
    presenter,
    (p, onMessage) => p.observeMessage(onMessage),
    (key) => {
      const text = studySuggestionMessageText(key, strings)
      if (text === null) return
      showMessage(text)
    },
  )
  if (!presenter) return null
  return (
    <StudySuggestionContent state={state} events={presenter}>
      <Snackbar message={message} dismissLabel={strings.ok} onDismiss={dismissMessage} />
    </StudySuggestionContent>
  )
}
