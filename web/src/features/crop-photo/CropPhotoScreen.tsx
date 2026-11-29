import { CropPhotoPresenter, type JsCropPhotoRoute, type JsCropPhotoState } from 'bibleplanner-shared'

import { useRootSnackbar } from '@/components/RootSnackbar'
import { useAction, usePresenter, useWatch } from '@/bridge/usePresenter'
import { photoMessageText } from '@/features/edit-profile/format'
import { useMessages } from '@/i18n/I18nProvider'
import { CropPhotoContent } from './CropPhotoContent'

/*
 * Why: the crop route over the shared CropPhotoViewModel, through its presenter. Its message (photo updated, or a photo
 * that couldn't be read) comes as the route closes, so it goes to the app's snackbar, which outlives it.
 */
export function CropPhotoScreen({ route }: { route: JsCropPhotoRoute }) {
  const { account: strings } = useMessages()
  const showMessage = useRootSnackbar()
  const presenter = usePresenter(() => new CropPhotoPresenter(route))
  const state = useWatch(presenter, (p, onChange: (state: JsCropPhotoState) => void) => p.observeState(onChange))
  useAction<CropPhotoPresenter, string>(
    presenter,
    (p, onMessage) => p.observeMessage(onMessage),
    (key) => {
      const text = photoMessageText(key, strings)
      if (text !== null) showMessage(text)
    },
  )
  if (!presenter) return null
  return <CropPhotoContent state={state} events={presenter} />
}
