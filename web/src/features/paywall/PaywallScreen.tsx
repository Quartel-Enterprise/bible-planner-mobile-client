import { PaywallPresenter, type JsPaywallError, type JsPaywallRoute, type JsPaywallState } from 'bibleplanner-shared'
import { useCallback, useRef, useState } from 'react'

import { LoadingState } from '@/components/LoadingState'
import { Snackbar, type SnackbarMessage } from '@/components/Snackbar'
import { useAction, usePresenter, useWatch } from '@/bridge/usePresenter'
import { useMessages } from '@/i18n/I18nProvider'
import { paywallErrorText } from './format'
import { PaywallContent } from './PaywallContent'

/*
 * The paywall over the shared PaywallViewModel, through its presenter, with a snackbar for a failed purchase or
 * restore. On the web a purchase opens the billing provider's checkout in a new tab, as in the Compose web app.
 */
export function PaywallScreen({ route }: { route: JsPaywallRoute }) {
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
  if (!presenter) return <LoadingState />
  return (
    <PaywallContent state={state} events={presenter}>
      <Snackbar message={message} dismissLabel={strings.ok} onDismiss={dismissMessage} />
    </PaywallContent>
  )
}
