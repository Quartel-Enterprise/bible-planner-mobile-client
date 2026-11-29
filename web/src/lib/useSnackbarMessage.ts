import { useCallback, useRef, useState } from 'react'

import type { SnackbarMessage } from '@/components/Snackbar'

/**
 * The message a screen's Snackbar shows: show gives each text a new id, so a repeated text restarts its time and is
 * announced again, and dismiss clears it. Both keep their identity, so the Snackbar's timer isn't restarted by renders.
 */
export function useSnackbarMessage(): [
  message: SnackbarMessage | null,
  show: (text: string) => void,
  dismiss: () => void,
] {
  const [message, setMessage] = useState<SnackbarMessage | null>(null)
  const lastId = useRef(0)
  const show = useCallback((text: string) => {
    lastId.current += 1
    setMessage({ id: lastId.current, text })
  }, [])
  const dismiss = useCallback(() => {
    setMessage(null)
  }, [])
  return [message, show, dismiss]
}
