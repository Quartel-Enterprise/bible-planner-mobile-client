import { Share } from 'lucide-react'
import { useMemo } from 'react'

import { Button } from '@/components/ui/button'
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'
import { useMessages } from '@/i18n/I18nProvider'
import { useOnce } from '@/lib/useOnce'
import { useIsTopScreen } from '@/navigation/screenVisibility'
import { pngDataUrl, shareQrCode } from './share'

/** The events the dialog sends: PixQrPresenter's handle methods, or a test's fake. */
export interface PixQrEvents {
  handleShare(): void
  handleDismiss(): void
}

interface Props {
  /** The QR code's PNG, undefined while it loads and null if it failed to. */
  image: Uint8Array | null | undefined
  /** The message shared with the code, read when the dialog opens; undefined while it loads, null if it failed to. */
  shareMessage: string | null | undefined
  /** Whether the browser can share, so the share button shows. */
  canShare: boolean
  events: PixQrEvents
}

/*
 * Why: the PIX QR code to scan with a banking app, dark on white in either theme so the apps read it best. It stays open
 * until its ViewModel pops it, so Close, Escape and a click outside only send the dismiss event, once. Share opens the
 * browser's share sheet itself, with the message read beforehand, and tells the ViewModel, which tracks it.
 */
export function PixQrContent({ image, shareMessage, canShare, events }: Props) {
  const { donation: strings, loading } = useMessages()
  const isTop = useIsTopScreen()
  const once = useOnce()
  const url = useMemo(() => (image ? pngDataUrl(image) : null), [image])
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
      <DialogContent className="sm:max-w-sm">
        <DialogHeader>
          <DialogTitle>{strings.pixQrTitle}</DialogTitle>
        </DialogHeader>
        <div className="mx-auto flex size-64 items-center justify-center rounded-2xl bg-white p-4">
          {url ? (
            <img src={url} alt={strings.pixQrDescription} className="size-full [image-rendering:pixelated]" />
          ) : (
            image !== null && (
              <p role="status" className="text-sm text-neutral-500">
                {loading}
              </p>
            )
          )}
        </div>
        <DialogDescription className="text-center">{strings.pixQrInstruction}</DialogDescription>
        <DialogFooter>
          {canShare && typeof shareMessage === 'string' && (
            <Button
              variant="outline"
              onClick={() => {
                // Why: the share sheet opens within the click, as the Web Share API wants the user's activation.
                void shareQrCode(shareMessage, image ?? null)
                events.handleShare()
              }}
            >
              <Share aria-hidden />
              {strings.share}
            </Button>
          )}
          <Button onClick={dismiss}>{strings.close}</Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  )
}
