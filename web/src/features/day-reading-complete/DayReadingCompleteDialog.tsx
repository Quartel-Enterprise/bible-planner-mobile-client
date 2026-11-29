import {
  DayReadingCompletePresenter,
  loadBookNames,
  type JsDayReadingCompleteRoute,
  type JsDayReadingCompleteState,
} from 'bibleplanner-shared'
import { useState } from 'react'

import { useBookNames } from '@/bridge/useBookNames'
import { useLoaded } from '@/bridge/useLoaded'
import { useAction, usePresenter, useWatch } from '@/bridge/usePresenter'
import { useRootSnackbar } from '@/components/RootSnackbar'
import { Snackbar } from '@/components/Snackbar'
import { useMessages } from '@/i18n/I18nProvider'
import { useSnackbarMessage } from '@/lib/useSnackbarMessage'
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
  // Why: the same cached read as useBookNames; null until it delivers (names, or none if the read failed).
  const haveBookNamesLoaded = useLoaded(loadBookNames) !== null
  const showRootSnackbar = useRootSnackbar()
  const [message, showMessage, dismissMessage] = useSnackbarMessage()
  const [offlineNoticeCount, setOfflineNoticeCount] = useState(0)
  useAction<DayReadingCompletePresenter, string>(
    presenter,
    (p, onMessage) => p.observeMessage(onMessage),
    (key) => {
      const text = messageText(key, strings)
      if (text === null) return
      if (key === 'never_show_confirmation') {
        showRootSnackbar(text)
        return
      }
      showMessage(text)
      setOfflineNoticeCount((count) => count + 1)
    },
  )
  if (!presenter) return null
  return (
    <DayReadingCompleteContent
      state={state ?? null}
      bookNames={haveBookNamesLoaded ? bookNames : null}
      offlineNoticeCount={offlineNoticeCount}
      events={presenter}
    >
      <Snackbar message={message} dismissLabel={strings.ok} onDismiss={dismissMessage} />
    </DayReadingCompleteContent>
  )
}
