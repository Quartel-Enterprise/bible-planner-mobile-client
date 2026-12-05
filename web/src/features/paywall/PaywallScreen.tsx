import { PaywallPresenter, type JsPaywallError, type JsPaywallRoute, type JsPaywallState } from 'bibleplanner-shared'
import { useCallback, useRef, useState } from 'react'

import { Snackbar, type SnackbarMessage } from '@/components/Snackbar'
import { useAction, usePresenter, useWatch } from '@/bridge/usePresenter'
import { useMessages } from '@/i18n/I18nProvider'
import { paywallErrorText } from './format'
import { PaywallContent } from './PaywallContent'

/*
 * Why: the shared PaywallViewModel loads the plans once, when it is created, and has no event that loads them again.
 * The retry of a failed load therefore draws the paywall anew under another key, which disposes the presenter and its
 * ViewModel and creates new ones, as leaving the screen and coming back does.
 */
export function PaywallScreen({ route }: { route: JsPaywallRoute }) {
  const [attempt, setAttempt] = useState(0)
  const retry = useCallback(() => {
    setAttempt((count) => count + 1)
  }, [])
  return <PaywallAttempt key={attempt} route={route} onRetry={retry} isRetried={attempt > 0} />
}

/*
 * The paywall over the shared PaywallViewModel, through its presenter, with a snackbar for a failed purchase or
 * restore. On the web a purchase opens the billing provider's checkout in a new tab, as in the Compose web app.
 */
function PaywallAttempt({
  route,
  onRetry,
  isRetried,
}: {
  route: JsPaywallRoute
  onRetry: () => void
  isRetried: boolean
}) {
  const { paywall: strings } = useMessages()
  const presenter = usePresenter(() => new PaywallPresenter(route))
  const state = useWatch(presenter, (p, onChange: (state: JsPaywallState) => void) => p.observeState(onChange))
  const [message, setMessage] = useState<SnackbarMessage | null>(null)
  const lastMessageId = useRef(0)
  const dismissMessage = useCallback(() => {
    setMessage(null)
  }, [])
  useAction<PaywallPresenter, JsPaywallError>(
    presenter,
    (p, onError) => p.observeError(onError),
    (error) => {
      lastMessageId.current += 1
      setMessage({ id: lastMessageId.current, text: paywallErrorText(error, strings) })
    },
  )
  return (
    <PaywallContent state={state ?? null} events={presenter} links={presenter} onRetry={onRetry} isRetried={isRetried}>
      <Snackbar message={message} dismissLabel={strings.ok} onDismiss={dismissMessage} />
    </PaywallContent>
  )
}
