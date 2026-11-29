import { loadBookNames, VerseSelectionPresenter, type JsVerseSelectionState } from 'bibleplanner-shared'
import { useEffect, useRef } from 'react'

import { useBookNames } from '@/bridge/useBookNames'
import { useAction, usePresenter, useWatch } from '@/bridge/usePresenter'
import { useRootSnackbar } from '@/components/RootSnackbar'
import { useMessages } from '@/i18n/I18nProvider'
import { beginCopy, type PendingCopy } from '@/lib/links'
import { useIsTopScreen } from '@/navigation/screenVisibility'
import { VerseSelectionContent } from './VerseSelectionContent'

/*
 * Why: the verse selection panel over the shared VerseSelectionViewModel, through its presenter, a dialog route over the
 * reader that keeps the reader in place. Its presenter's dispose() clears the selection, so it lasts through
 * StrictMode's remount. The panel hides while a screen pushed over the reader (sharing, the paywall) covers it, keeping
 * its ViewModel. Copy starts the clipboard write in its click, which Safari requires, and finishes it with the text the
 * ViewModel sends; the panel says the verses were copied once the browser's copy succeeds.
 */
export function VerseSelectionPanel() {
  const strings = useMessages().verseSelection
  const presenter = usePresenter(() => new VerseSelectionPresenter(), { isLasting: true })
  const state = useWatch(presenter, (p, onChange: (state: JsVerseSelectionState) => void) => p.observeState(onChange))
  const bookNames = useBookNames(loadBookNames)
  const showSnackbar = useRootSnackbar()
  const isTop = useIsTopScreen()
  const pendingCopy = useRef<PendingCopy | null>(null)
  useEffect(
    () => () => {
      pendingCopy.current?.cancel()
    },
    [],
  )
  useAction<VerseSelectionPresenter, string>(
    presenter,
    (p, onCopy) => p.observeCopy(onCopy),
    (text) => {
      const copy = pendingCopy.current ?? beginCopy()
      pendingCopy.current = null
      void copy.complete(text).then((isCopied) => {
        if (isCopied) showSnackbar(strings.copied)
      })
    },
  )
  if (!presenter || !state || !isTop) return null
  return (
    <VerseSelectionContent
      state={state}
      bookNames={bookNames}
      events={presenter}
      onCopyClick={() => {
        pendingCopy.current?.cancel()
        pendingCopy.current = beginCopy()
      }}
    />
  )
}
