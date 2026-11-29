import { AddNotesFreeWarningPresenter, type JsAddNotesFreeWarningRoute } from 'bibleplanner-shared'

import { usePresenter } from '@/bridge/usePresenter'
import { AddNotesFreeWarningContent } from './AddNotesFreeWarningContent'

/** The free notes limit warning over the shared AddNotesFreeWarningViewModel, through its presenter. */
export function AddNotesFreeWarningDialog({ route }: { route: JsAddNotesFreeWarningRoute }) {
  const presenter = usePresenter(() => new AddNotesFreeWarningPresenter(route))
  if (!presenter) return null
  return <AddNotesFreeWarningContent warning={presenter} />
}
