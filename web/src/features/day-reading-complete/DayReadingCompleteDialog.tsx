import {
  DayReadingCompletePresenter,
  loadBookNames,
  type JsDayReadingCompleteRoute,
  type JsDayReadingCompleteState,
} from 'bibleplanner-shared'
import { useCallback, useRef, useState } from 'react'

import { useBookNames } from '@/bridge/useBookNames'
import { useAction, usePresenter, useWatch } from '@/bridge/usePresenter'
import { useRootSnackbar } from '@/components/RootSnackbar'
import { Snackbar, type SnackbarMessage } from '@/components/Snackbar'
import { useMessages } from '@/i18n/I18nProvider'
import { DayReadingCompleteContent } from './DayReadingCompleteContent'
import { messageText } from './format'

/*
 * The day reading complete sheet over the shared DayReadingCompleteViewModel, through its presenter. The offline notice
 * shows in the sheet, which stays open to try again; the "won't show again" one in the app's snackbar, since the sheet
 * closes with it.
 */
export function DayReadingCompleteDialog({ route }: { route: JsDayReadingCompleteRoute }) {
  const { dayReadingComplete: strings } = useMessages()
  const presenter = usePresenter(() => new DayReadingCompletePresenter(route))
  const state = useWatch(presenter, (p, onChange: (state: JsDayReadingCompleteState | null | undefined) => void) =>
    p.observeState(onChange),
  )
  const bookNames = useBookNames(loadBookNames)
  const showRootSnackbar = useRootSnackbar()
  const [message, setMessage] = useState<SnackbarMessage | null>(null)
  const lastMessageId = useRef(0)
  const dismissMessage = useCallback(() => {
    setMessage(null)
  }, [])
  useAction<DayReadingCompletePresenter, string>(
    presenter,
    (p, onMessage) => p.observeMessage(onMessage),
    (key) => {
      const text = messageText(key, strings)
      if (text === null) return
      if (key === 'never_show_confirmation') {
        showRootSnackbar(text, strings.ok)
        return
      }
      lastMessageId.current += 1
      setMessage({ id: lastMessageId.current, text })
    },
  )
  if (!presenter) return null
  return (
    <DayReadingCompleteContent state={state ?? null} bookNames={bookNames} events={presenter}>
      <Snackbar message={message} dismissLabel={strings.ok} onDismiss={dismissMessage} />
    </DayReadingCompleteContent>
  )
}
