import { loadBookNames, VerseSelectionPresenter, type JsVerseSelectionState } from 'bibleplanner-shared'

import { useShowAppSnackbar } from '@/components/AppSnackbar'
import { useBookNames } from '@/bridge/useBookNames'
import { useAction, useLastingPresenter, useWatch } from '@/bridge/usePresenter'
import { useMessages } from '@/i18n/I18nProvider'
import { copyText } from '@/lib/links'
import { useIsTopScreen } from '@/navigation/screenVisibility'
import { VerseSelectionContent } from './VerseSelectionContent'

/*
 * Why: the verse selection panel over the shared VerseSelectionViewModel, through its presenter, a dialog route over the
 * reader that keeps the reader in place. Its presenter's dispose() clears the selection, so it lasts through
 * StrictMode's remount. The panel hides while a screen pushed over the reader (sharing, the paywall) covers it, keeping
 * its ViewModel, and says the verses were copied once the browser's copy succeeds.
 */
export function VerseSelectionPanel() {
  const strings = useMessages().verseSelection
  const presenter = useLastingPresenter(() => new VerseSelectionPresenter())
  const state = useWatch(presenter, (p, onChange: (state: JsVerseSelectionState) => void) => p.observeState(onChange))
  const bookNames = useBookNames(loadBookNames)
  const showSnackbar = useShowAppSnackbar()
  const isTop = useIsTopScreen()
  useAction<VerseSelectionPresenter, string>(
    presenter,
    (p, onCopy) => p.observeCopy(onCopy),
    (text) => {
      void copyText(text).then((isCopied) => {
        if (isCopied) showSnackbar(strings.copied)
      })
    },
  )
  if (!presenter || !state || !isTop) return null
  return <VerseSelectionContent state={state} bookNames={bookNames} events={presenter} />
}
