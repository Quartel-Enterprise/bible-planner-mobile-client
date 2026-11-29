import { ProfilePresenter, type JsProfileState } from 'bibleplanner-shared'

import { LoadingState } from '@/components/LoadingState'
import { Snackbar } from '@/components/Snackbar'
import { useAction, usePresenter, useWatch } from '@/bridge/usePresenter'
import { useMessages } from '@/i18n/I18nProvider'
import { useSnackbarMessage } from '@/lib/useSnackbarMessage'
import { openExternalLink } from '@/lib/links'
import { profileMessageText } from './format'
import { ProfileContent } from './ProfileContent'

/** The Profile tab over the shared ProfileViewModel, through its presenter. */
export function ProfileScreen() {
  const { profile: strings } = useMessages()
  const presenter = usePresenter(() => new ProfilePresenter())
  const state = useWatch(presenter, (p, onChange: (state: JsProfileState) => void) => p.observeState(onChange))
  const [message, showMessage, dismissMessage] = useSnackbarMessage()
  useAction<ProfilePresenter, string>(
    presenter,
    (p, onMessage) => p.observeMessage(onMessage),
    (key) => {
      const text = profileMessageText(key, strings)
      if (text === null) return
      showMessage(text)
    },
  )
  useAction<ProfilePresenter, string>(presenter, (p, onOpenLink) => p.observeOpenLink(onOpenLink), openExternalLink)
  // Why: until the presenter exists there is nothing to send events to, and no state to draw anyway.
  if (!presenter) return <LoadingState />
  return (
    <>
      <ProfileContent state={state} events={presenter} />
      <Snackbar message={message} dismissLabel={strings.ok} onDismiss={dismissMessage} />
    </>
  )
}
