import { DeleteAllProgressPresenter } from 'bibleplanner-shared'
import { useState } from 'react'

import { useAction, usePresenter, useWatch } from '@/bridge/usePresenter'
import { DeleteProgressContent } from './DeleteProgressContent'

/** The delete all progress confirmation over the shared DeleteAllProgressViewModel, through its presenter. */
export function DeleteProgressDialog() {
  const presenter = usePresenter(() => new DeleteAllProgressPresenter())
  const status = useWatch(presenter, (p, onChange: (status: string) => void) => p.observeStatus(onChange))
  const [errorCount, setErrorCount] = useState(0)
  useAction(
    presenter,
    (p, onError) => p.observeError(onError),
    () => {
      setErrorCount((count) => count + 1)
    },
  )
  if (!presenter) return null
  return <DeleteProgressContent status={status} errorCount={errorCount} events={presenter} />
}
