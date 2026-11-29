import { PixQrPresenter } from 'bibleplanner-shared'

import { useAction, usePresenter, useWatch } from '@/bridge/usePresenter'
import { PixQrContent } from './PixQrContent'
import { canShare, shareQrCode } from './share'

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
  useAction<PixQrPresenter, string>(
    presenter,
    (p, onShare) => p.observeShare(onShare),
    (message) => {
      void shareQrCode(message, image ?? null)
    },
  )
  if (!presenter) return null
  return <PixQrContent image={image} canShare={canShare()} events={presenter} />
}
