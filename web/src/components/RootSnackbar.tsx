import { createContext, useCallback, useContext, useRef, useState, type ReactNode } from 'react'

import { Snackbar, type SnackbarMessage } from './Snackbar'

/** Shows a message in the app's snackbar, with the label of its dismiss button. */
type ShowRootSnackbar = (text: string, dismissLabel: string) => void

const RootSnackbarContext = createContext<ShowRootSnackbar>(() => undefined)

/*
 * Why: the web's take on the shared root's snackbar (AppSnackbarController): a message emitted as a dialog route closes
 * (the day reading complete's "won't show again") outlives that dialog, so it shows here, above every screen.
 */
export function RootSnackbarProvider({ children }: { children: ReactNode }) {
  const [shown, setShown] = useState<{ message: SnackbarMessage; dismissLabel: string } | null>(null)
  const lastId = useRef(0)
  const show = useCallback<ShowRootSnackbar>((text, dismissLabel) => {
    lastId.current += 1
    setShown({ message: { id: lastId.current, text }, dismissLabel })
  }, [])
  const dismiss = useCallback(() => {
    setShown(null)
  }, [])
  return (
    <RootSnackbarContext value={show}>
      {children}
      <Snackbar message={shown?.message ?? null} dismissLabel={shown?.dismissLabel ?? ''} onDismiss={dismiss} />
    </RootSnackbarContext>
  )
}

// eslint-disable-next-line react-refresh/only-export-components -- the hook belongs with its provider
export function useRootSnackbar(): ShowRootSnackbar {
  return useContext(RootSnackbarContext)
}
