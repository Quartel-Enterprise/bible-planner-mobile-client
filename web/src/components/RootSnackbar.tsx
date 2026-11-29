import { createContext, use, useCallback, useEffect, useMemo, useRef, useState, type ReactNode } from 'react'

import { Snackbar, type SnackbarMessage } from '@/components/Snackbar'
import { useMessages } from '@/i18n/I18nProvider'

interface RootSnackbarValue {
  message: SnackbarMessage | null
  dismiss: () => void
  /** The hosts mounted, the last one drawing the message. */
  hosts: readonly symbol[]
  addHost: (host: symbol) => () => void
}

const RootSnackbarContext = createContext<RootSnackbarValue | null>(null)

/** Why apart: show never changes, so the dialogs that only show a message don't render again on each message. */
const ShowMessageContext = createContext<((text: string) => void) | null>(null)

/*
 * Why: the web's take on the Compose root's snackbar (AppSnackbarController): a route that closes as it reports
 * something (signed out, account deleted, name updated) can't show the message itself, so it hands it to the app,
 * which outlives it. A modal dialog hides and blocks everything outside it, so while a dialog that hosts the snackbar
 * is open (account details, under the rename it opened) the message shows inside that dialog instead of at the root.
 * The root's snackbar stays in the page meanwhile, empty, so its live region is there to announce the next message.
 */
export function RootSnackbarProvider({ children }: { children: ReactNode }) {
  const { account: strings } = useMessages()
  const [message, setMessage] = useState<SnackbarMessage | null>(null)
  const [hosts, setHosts] = useState<readonly symbol[]>([])
  const lastId = useRef(0)
  const show = useCallback((text: string) => {
    lastId.current += 1
    setMessage({ id: lastId.current, text })
  }, [])
  const dismiss = useCallback(() => {
    setMessage(null)
  }, [])
  const addHost = useCallback((host: symbol) => {
    setHosts((current) => [...current, host])
    return () => {
      setHosts((current) => current.filter((other) => other !== host))
    }
  }, [])
  const value = useMemo(() => ({ message, dismiss, hosts, addHost }), [message, dismiss, hosts, addHost])
  return (
    <ShowMessageContext value={show}>
      <RootSnackbarContext value={value}>
        {children}
        <Snackbar message={hosts.length === 0 ? message : null} dismissLabel={strings.ok} onDismiss={dismiss} />
      </RootSnackbarContext>
    </ShowMessageContext>
  )
}

/** Shows a message on the app's snackbar; a no-op outside the provider (a component's own tests). */
// eslint-disable-next-line react-refresh/only-export-components -- the hook belongs with its provider
export function useRootSnackbar(): (text: string) => void {
  return use(ShowMessageContext) ?? ignore
}

function ignore() {
  // Why: nothing to show the message on outside the app.
}

/** Draws the app's snackbar inside the dialog it is rendered in, while it is the last host mounted. */
export function RootSnackbarHost() {
  const { account: strings } = useMessages()
  const context = use(RootSnackbarContext)
  const [host] = useState(() => Symbol('snackbar host'))
  const addHost = context?.addHost
  useEffect(() => addHost?.(host), [addHost, host])
  if (!context || context.hosts.at(-1) !== host) return null
  return <Snackbar message={context.message} dismissLabel={strings.ok} onDismiss={context.dismiss} />
}
