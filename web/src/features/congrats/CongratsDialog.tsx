import { CongratsPresenter } from 'bibleplanner-shared'

import { usePresenter } from '@/bridge/usePresenter'
import { CongratsContent } from './CongratsContent'

/** The purchase's congratulations over the shared CongratsViewModel, through its presenter. */
export function CongratsDialog() {
  const presenter = usePresenter(() => new CongratsPresenter())
  if (!presenter) return null
  return <CongratsContent events={presenter} />
}
