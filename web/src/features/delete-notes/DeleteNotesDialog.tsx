import { DeleteNotesPresenter, type JsDeleteNotesRoute } from 'bibleplanner-shared'

import { usePresenter } from '@/bridge/usePresenter'
import { DeleteNotesContent } from './DeleteNotesContent'

/** The delete notes confirmation over the shared DeleteNotesViewModel, through its presenter. */
export function DeleteNotesDialog({ route }: { route: JsDeleteNotesRoute }) {
  const presenter = usePresenter(() => new DeleteNotesPresenter(route))
  if (!presenter) return null
  return <DeleteNotesContent events={presenter} />
}
