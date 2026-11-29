import { DeleteHighlightColorPresenter, type JsDeleteHighlightColorRoute } from 'bibleplanner-shared'

import { useAction, usePresenter } from '@/bridge/usePresenter'
import { useShowAppSnackbar } from '@/components/AppSnackbar'
import { useMessages } from '@/i18n/I18nProvider'
import { DeleteHighlightColorContent } from './DeleteHighlightColorContent'

/*
 * The custom color removal over the shared DeleteHighlightColorViewModel, through its presenter. The dialog pops right
 * after the color is gone, so the notice goes to the app's snackbar, as the other UIs show it on the root's.
 */
export function DeleteHighlightColorDialog({ route }: { route: JsDeleteHighlightColorRoute }) {
  const strings = useMessages().deleteHighlightColor
  const presenter = usePresenter(() => new DeleteHighlightColorPresenter(route))
  const showSnackbar = useShowAppSnackbar()
  useAction<DeleteHighlightColorPresenter, boolean>(
    presenter,
    (p, onDeleted) => p.observeDeletion(onDeleted),
    (hasKeptHighlights) => {
      showSnackbar(hasKeptHighlights ? strings.removedKept : strings.removed)
    },
  )
  if (!presenter) return null
  return <DeleteHighlightColorContent events={presenter} />
}
