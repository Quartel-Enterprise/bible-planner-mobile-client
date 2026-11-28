import { CircleUserRound, Trash2, X, type LucideIcon } from 'lucide-react'
import { useState } from 'react'

import { RootSnackbarHost } from '@/components/RootSnackbar'
import { Button } from '@/components/ui/button'
import { Dialog, DialogContent, DialogTitle } from '@/components/ui/dialog'
import { Avatar } from '@/features/profile/Avatar'
import { useMessages } from '@/i18n/I18nProvider'
import { useOnce } from '@/lib/useOnce'
import { cn } from '@/lib/utils'
import { useIsTopScreen } from '@/navigation/screenVisibility'
import type { ProfilePhotoEvents, ProfilePhotoState } from './model'

interface ShortcutProps {
  icon: LucideIcon
  label: string
  isDestructive?: boolean
  isDisabled: boolean
  onClick: () => void
}

function PhotoShortcut({ icon: Icon, label, isDestructive = false, isDisabled, onClick }: ShortcutProps) {
  return (
    <button
      type="button"
      disabled={isDisabled}
      className="flex w-20 flex-col items-center gap-2 rounded-xl text-sm text-white outline-none focus-visible:ring-[3px] focus-visible:ring-white/60 disabled:opacity-50"
      onClick={onClick}
    >
      <span
        className={cn(
          'flex size-14 items-center justify-center rounded-full bg-white/15',
          isDestructive && 'bg-red-400/25 text-red-300',
        )}
      >
        <Icon aria-hidden className="size-6" />
      </span>
      <span className={cn(isDestructive && 'text-red-300')}>{label}</span>
    </button>
  )
}

interface Props {
  state: ProfilePhotoState | null
  /** How many messages the ViewModel sent, each one the end of a shortcut's change. */
  messageCount: number
  events: ProfilePhotoEvents
}

/** A shortcut's change, and the state and message count it was started from. */
interface PendingChange {
  state: ProfilePhotoState | null
  messageCount: number
}

/*
 * Why: the profile's photo shown large over a blurred page, with the shortcuts the web can finish (the provider's
 * photo, removing it) and a close button, as the shared expanded photo, which fills the window. It stays open as the
 * photo changes, so its message shows inside it; Close, Escape and a click outside pop the route once. A shortcut's
 * change ends with a message, so the shortcuts stay off from a click until the next message or state arrives, and a
 * double click doesn't make the change twice.
 */
export function ExpandedPhotoContent({ state, messageCount, events }: Props) {
  const { account: strings } = useMessages()
  const once = useOnce()
  const [pending, setPending] = useState<PendingChange | null>(null)
  const isChanging = pending !== null && pending.state === state && pending.messageCount === messageCount
  const change = (action: () => void) => {
    if (isChanging) return
    setPending({ state, messageCount })
    action()
  }
  const isTop = useIsTopScreen()
  const dismiss = () => {
    once(() => {
      events.handleDismiss()
    })
  }
  return (
    <Dialog
      open={isTop}
      onOpenChange={(open) => {
        if (!open) dismiss()
      }}
    >
      <DialogContent
        aria-describedby={undefined}
        className="inset-0 flex h-full max-w-none translate-none flex-col items-center justify-center gap-7 rounded-none border-none bg-black/30 p-6 shadow-none backdrop-blur-lg sm:max-w-none"
        onClick={(event) => {
          // Why: the photo fills the window, so a click on the blurred page around it closes it, as outside a dialog.
          if (event.target === event.currentTarget) dismiss()
        }}
      >
        <DialogTitle className="sr-only">{strings.photo.title}</DialogTitle>
        <Avatar
          photoUrl={state?.photoUrl}
          displayName={state?.displayName}
          className="size-50 text-5xl shadow-2xl sm:size-65"
        />
        <div className="flex gap-5">
          {state?.canUseProviderPhoto && (
            <PhotoShortcut
              icon={CircleUserRound}
              label={strings.photo.shortProvider}
              isDisabled={isChanging}
              onClick={() => {
                change(() => {
                  events.handleUseProviderPhotoClick()
                })
              }}
            />
          )}
          {state?.canRemovePhoto && (
            <PhotoShortcut
              icon={Trash2}
              label={strings.photo.shortRemove}
              isDestructive
              isDisabled={isChanging}
              onClick={() => {
                change(() => {
                  events.handleRemovePhotoClick()
                })
              }}
            />
          )}
        </div>
        <p className="max-w-xs text-center text-sm text-white/80">{strings.photo.photoUnavailable}</p>
        <Button
          variant="ghost"
          size="icon"
          aria-label={strings.photo.close}
          className="fixed top-4 right-4 size-11 rounded-full bg-black/30 text-white hover:bg-black/45 hover:text-white"
          onClick={dismiss}
        >
          <X aria-hidden className="size-6" />
        </Button>
        <RootSnackbarHost />
      </DialogContent>
    </Dialog>
  )
}
