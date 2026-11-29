import { ProfilePhotoPresenter, type JsProfilePhotoState } from 'bibleplanner-shared'
import { useState } from 'react'

import { useRootSnackbar } from '@/components/RootSnackbar'
import { useAction, usePresenter, useWatch } from '@/bridge/usePresenter'
import { useMessages } from '@/i18n/I18nProvider'
import { photoMessageText } from './format'
import { PhotoSourceContent } from './PhotoSourceContent'
import { ExpandedPhotoContent } from './ExpandedPhotoContent'

/*
 * Why: the photo sheet (isSheet) and the expanded photo share ProfilePhotoViewModel through its presenter, which also
 * opens the crop route for a picked photo. The sheet's message follows its close, and each dialog hosts the snackbar
 * while it stays open, so both hand their messages to the app's snackbar.
 */
function ProfilePhotoDialog({ isSheet }: { isSheet: boolean }) {
  const { account: strings } = useMessages()
  const showMessage = useRootSnackbar()
  const [messageCount, setMessageCount] = useState(0)
  const presenter = usePresenter(() => new ProfilePhotoPresenter(isSheet))
  const state = useWatch(presenter, (p, onChange: (state: JsProfilePhotoState) => void) => p.observeState(onChange))
  useAction<ProfilePhotoPresenter, string>(
    presenter,
    (p, onMessage) => p.observeMessage(onMessage),
    (key) => {
      setMessageCount((count) => count + 1)
      const text = photoMessageText(key, strings)
      if (text !== null) showMessage(text)
    },
  )
  if (!presenter) return null
  return isSheet ? (
    <PhotoSourceContent state={state} events={presenter} />
  ) : (
    <ExpandedPhotoContent state={state} messageCount={messageCount} events={presenter} />
  )
}

/** The photo sheet that edit profile opens. */
export function PhotoSourceDialog() {
  return <ProfilePhotoDialog isSheet />
}

/** The profile's photo shown large, which the Profile tab's avatar opens. */
export function ExpandedPhotoDialog() {
  return <ProfilePhotoDialog isSheet={false} />
}
