import { CircleUserRound, Images, Trash2 } from 'lucide-react'

import { RootSnackbarHost } from '@/components/RootSnackbar'
import { SheetDialog } from '@/components/SheetDialog'
import { useMessages } from '@/i18n/I18nProvider'
import { useOnce } from '@/lib/useOnce'
import { SheetActionRow } from './EditProfileContent'
import type { ProfilePhotoEvents, ProfilePhotoState } from './model'
import { usePhotoPicker } from './usePhotoPicker'

/*
 * Why: the photo sheet, with the shared sheet's rows: going back to the provider's photo, choosing one from the gallery
 * (the browser's file chooser, opened from the click) and removing the shown one. The camera is never offered on the
 * web. A picked photo replaces the sheet with the crop screen, and the provider and remove rows' change closes it, so
 * only the first of those is sent; a photo the ViewModel refuses (too large, unreadable) leaves the sheet open with its
 * message, shown inside it, for another pick. Done and Escape have their own guard, so they still pop the route, once,
 * after a row whose change never came.
 */
export function PhotoSourceContent({ state, events }: { state: ProfilePhotoState | null; events: ProfilePhotoEvents }) {
  const { account: strings } = useMessages()
  const pick = useOnce()
  const dismissOnce = useOnce()
  const picker = usePhotoPicker((file) => {
    events.handleImagePicked(file)
  })
  const isReady = state !== null && !state.isLoading
  return (
    <SheetDialog
      title={strings.photo.title}
      doneLabel={strings.done}
      onDismiss={() => {
        dismissOnce(() => {
          events.handleDismiss()
        })
      }}
    >
      <div className="-mx-3 flex flex-col">
        {isReady && state.canUseProviderPhoto && (
          <SheetActionRow
            icon={CircleUserRound}
            label={strings.photo.useProvider}
            onClick={() => {
              pick(() => {
                events.handleUseProviderPhotoClick()
              })
            }}
          />
        )}
        <SheetActionRow
          icon={Images}
          label={strings.photo.gallery}
          onClick={() => {
            picker.open()
            events.handlePickFromGalleryClick()
          }}
        />
        {isReady && state.canRemovePhoto && (
          <SheetActionRow
            icon={Trash2}
            label={strings.photo.remove}
            isDestructive
            onClick={() => {
              pick(() => {
                events.handleRemovePhotoClick()
              })
            }}
          />
        )}
      </div>
      {picker.input}
      <RootSnackbarHost />
    </SheetDialog>
  )
}
