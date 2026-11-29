import { PixQrPresenter } from 'bibleplanner-shared'

import { usePresenter, useWatch } from '@/bridge/usePresenter'
import { PixQrContent } from './PixQrContent'
import { canShare } from './share'

/** The PIX QR code over the shared PixQrViewModel, through its presenter; the browser's share sheet shares it. */
export function PixQrDialog() {
  const presenter = usePresenter(() => new PixQrPresenter())
  // Why: wrapped, so a failed read (null) is told apart from one still loading (useWatch's null).
  const loaded = useWatch(presenter, (p, onLoaded: (loaded: { image: Uint8Array | null }) => void) =>
    p.loadImage((bytes) => {
      onLoaded({ image: bytes ? new Uint8Array(bytes.buffer, bytes.byteOffset, bytes.byteLength) : null })
    }),
  )
  const image = loaded ? loaded.image : undefined
  // Why: read when the dialog opens, so the click shares at once; wrapped like the image, for the same reason.
  const loadedMessage = useWatch(presenter, (p, onLoaded: (loaded: { message: string | null }) => void) =>
    p.loadShareMessage((message) => {
      onLoaded({ message: message ?? null })
    }),
  )
  if (!presenter) return null
  return (
    <PixQrContent
      image={image}
      shareMessage={loadedMessage ? loadedMessage.message : undefined}
      canShare={canShare()}
      events={presenter}
    />
  )
}
