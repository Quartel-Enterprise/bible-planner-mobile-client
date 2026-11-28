import { useState } from 'react'

import { useAction, type Watch } from '@/bridge/usePresenter'
import { useRootSnackbar } from '@/components/RootSnackbar'

/** A presenter whose ViewModel reports "success" as its route closes, or "error" while it stays open to ask again. */
interface OutcomePresenter {
  observeMessage(onMessage: (key: string) => void): Watch
}

/**
 * Follows the outcome of a sign out or a deletion: a success goes to the app's snackbar, since the route closes with
 * it, and each failure is counted, so the dialog shows it and may answer again.
 */
export function useOutcome(presenter: OutcomePresenter | null, successText: string): number {
  const showMessage = useRootSnackbar()
  const [errorCount, setErrorCount] = useState(0)
  useAction<OutcomePresenter, string>(
    presenter,
    (p, onMessage) => p.observeMessage(onMessage),
    (key) => {
      if (key === 'success') showMessage(successText)
      else if (key === 'error') setErrorCount((count) => count + 1)
    },
  )
  return errorCount
}
