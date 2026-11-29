import { PendingBibleUpdatesPresenter, type JsPendingBibleUpdate } from 'bibleplanner-shared'

import { usePresenter, useWatch } from '@/bridge/usePresenter'
import { PendingBibleUpdatesContent } from './PendingBibleUpdatesContent'

/** The pending Bible updates prompt over the shared PendingBibleUpdatesViewModel, through its presenter. */
export function PendingBibleUpdatesDialog() {
  const presenter = usePresenter(() => new PendingBibleUpdatesPresenter())
  const updates = useWatch(presenter, (p, onChange: (updates: JsPendingBibleUpdate[]) => void) =>
    p.observeUpdates(onChange),
  )
  if (!presenter) return null
  return <PendingBibleUpdatesContent updates={updates} events={presenter} />
}
