import { AnnotationsPresenter, loadBookNames, type JsAnnotationsState } from 'bibleplanner-shared'

import { LoadingState } from '@/components/LoadingState'
import { Snackbar } from '@/components/Snackbar'
import { useBookNames } from '@/bridge/useBookNames'
import { useAction, usePresenter, useWatch } from '@/bridge/usePresenter'
import { useMessages } from '@/i18n/I18nProvider'
import { useScreenLabel } from '@/navigation/screenPath'
import { useSnackbarMessage } from '@/lib/useSnackbarMessage'
import { AnnotationsContent } from './AnnotationsContent'

/** The annotations route over the shared AnnotationsViewModel, through its presenter. */
export function AnnotationsScreen() {
  const strings = useMessages().annotations
  const presenter = usePresenter(() => new AnnotationsPresenter())
  const state = useWatch(presenter, (p, onChange: (state: JsAnnotationsState) => void) => p.observeState(onChange))
  const bookNames = useBookNames(loadBookNames)
  const [message, showMessage, dismissMessage] = useSnackbarMessage()
  // Why: the reader opened from an annotation names the list as where it came from.
  useScreenLabel(strings.title)
  useAction(
    presenter,
    (p, onRemoved) => p.observeAnnotationRemoved(onRemoved),
    () => {
      showMessage(strings.removed)
    },
  )
  // Why: until the presenter exists there is nothing to send events to, and no state to draw anyway.
  if (!presenter) return <LoadingState />
  return (
    <>
      <AnnotationsContent state={state} bookNames={bookNames} events={presenter} />
      <Snackbar message={message} dismissLabel={strings.ok} onDismiss={dismissMessage} />
    </>
  )
}
