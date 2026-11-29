import { createContext, use, useCallback, useRef, useState, type ReactNode } from 'react'

import { Snackbar, type SnackbarMessage } from '@/components/Snackbar'
import { useMessages } from '@/i18n/I18nProvider'

const ShowAppSnackbarContext = createContext<(text: string) => void>(() => undefined)

/*
 * Why: the web's take on the app root's snackbar (AppSnackbarController on Compose, NativeSnackbar on iOS), for a notice
 * that outlives the route that sends it, such as the custom color removal, whose dialog pops right after. Its dismiss
 * label is the verse selection panel's, as only the verse actions show root notices so far.
 */
export function AppSnackbarProvider({ children }: { children: ReactNode }) {
  const { verseSelection: strings } = useMessages()
  const [message, setMessage] = useState<SnackbarMessage | null>(null)
  const lastMessageId = useRef(0)
  const show = useCallback((text: string) => {
    lastMessageId.current += 1
    setMessage({ id: lastMessageId.current, text })
  }, [])
  const dismiss = useCallback(() => {
    setMessage(null)
  }, [])
  return (
    <ShowAppSnackbarContext value={show}>
      {children}
      <Snackbar message={message} dismissLabel={strings.ok} onDismiss={dismiss} />
    </ShowAppSnackbarContext>
  )
}

/** Shows a message in the app's snackbar; outside an AppSnackbarProvider it does nothing. */
// eslint-disable-next-line react-refresh/only-export-components -- the hook belongs with its provider
export function useShowAppSnackbar(): (text: string) => void {
  return use(ShowAppSnackbarContext)
}
