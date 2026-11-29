import { DeleteVersionPresenter, type JsDeleteVersionRoute } from 'bibleplanner-shared'

import { usePresenter, useWatch } from '@/bridge/usePresenter'
import { DeleteVersionContent } from './DeleteVersionContent'

/** The delete Bible version confirmation over the shared DeleteVersionViewModel, through its presenter. */
export function DeleteVersionDialog({ route }: { route: JsDeleteVersionRoute }) {
  const presenter = usePresenter(() => new DeleteVersionPresenter(route))
  const isDeleting = useWatch(presenter, (p, onChange: (isDeleting: boolean) => void) => p.observeIsDeleting(onChange))
  if (!presenter) return null
  return <DeleteVersionContent isDeleting={isDeleting ?? false} events={presenter} />
}
