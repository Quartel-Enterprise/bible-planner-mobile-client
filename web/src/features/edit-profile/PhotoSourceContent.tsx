import { CircleUserRound, Trash2 } from 'lucide-react'

import { SheetDialog } from '@/components/SheetDialog'
import { useMessages } from '@/i18n/I18nProvider'
import { useOnce } from '@/lib/useOnce'
import { SheetActionRow } from './EditProfileContent'
import type { ProfilePhotoEvents, ProfilePhotoState } from './model'

/*
 * Why: the photo sheet, with the rows the shared sheet shows that the web can finish: going back to the provider's
 * photo and removing the shown one. Picking a new photo leads to the shared crop screen, which the web can't draw yet,
 * so the sheet says so instead of offering the gallery and the camera. Each row's change closes the sheet, so only the
 * first answer is sent.
 */
export function PhotoSourceContent({ state, events }: { state: ProfilePhotoState | null; events: ProfilePhotoEvents }) {
  const { account: strings } = useMessages()
  const once = useOnce()
  return (
    <SheetDialog
      title={strings.photo.title}
      doneLabel={strings.done}
      onDismiss={() => {
        once(() => {
          events.handleDismiss()
        })
      }}
    >
      {state && !state.isLoading && (state.canUseProviderPhoto || state.canRemovePhoto) && (
        <div className="-m-3 flex flex-col">
          {state.canUseProviderPhoto && (
            <SheetActionRow
              icon={CircleUserRound}
              label={strings.photo.useProvider}
              onClick={() => {
                once(() => {
                  events.handleUseProviderPhotoClick()
                })
              }}
            />
          )}
          {state.canRemovePhoto && (
            <SheetActionRow
              icon={Trash2}
              label={strings.photo.remove}
              isDestructive
              onClick={() => {
                once(() => {
                  events.handleRemovePhotoClick()
                })
              }}
            />
          )}
        </div>
      )}
      <p className="text-sm text-muted-foreground">{strings.photo.photoUnavailable}</p>
    </SheetDialog>
  )
}
