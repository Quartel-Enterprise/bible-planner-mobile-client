import { useCallback, useEffect, useRef } from 'react'

import { copyText } from '@/lib/links'
import { useTransientFlag } from '@/lib/useTransientFlag'

/**
 * Copies text and turns the "copied" notice on for durationMs only once the browser copied it, so a refused copy
 * (no permission, an insecure page) never claims the address was copied. A copy that lands after the screen went away
 * shows nothing.
 */
export function useCopyWithNotice(
  durationMs: number,
  copy: (text: string) => Promise<boolean> = copyText,
): [isCopied: boolean, copy: (text: string) => void] {
  const [isCopied, showCopied] = useTransientFlag(durationMs)
  const isMounted = useRef(true)
  useEffect(() => {
    isMounted.current = true
    return () => {
      isMounted.current = false
    }
  }, [])
  const copyAndNotify = useCallback(
    (text: string) => {
      void copy(text).then((copied) => {
        if (copied && isMounted.current) showCopied()
      })
    },
    [copy, showCopied],
  )
  return [isCopied, copyAndNotify]
}
