import { useAction } from '@/bridge/usePresenter'
import type { Watch } from '@/bridge/usePresenter'
import { useRootSnackbar } from '@/components/RootSnackbar'
import { useMessages } from '@/i18n/I18nProvider'
import type { ShareVerseMessages } from '@/i18n/messages'
import type { ShareVerseAction } from './model'
import { downloadImage, type ShareOutcome } from './sharing'

/** What the presenter offers for its actions: ShareVersePresenter, or a test's fake. */
export interface ShareVerseActionSource {
  observeAction(onAction: (action: ShareVerseAction) => void): Watch
}

/** The notice a text share ends with: copied when it fell back to the clipboard, failed when that refused too. */
export function textShareMessage(outcome: ShareOutcome, strings: ShareVerseMessages): string | null {
  if (outcome === 'copied') return strings.copied
  if (outcome === 'failed') return strings.textShareFailed
  return null
}

/** The notice an image share ends with: saved when it fell back to the download, failed when that failed too. */
export function imageShareMessage(outcome: ShareOutcome, strings: ShareVerseMessages): string | null {
  if (outcome === 'downloaded') return strings.imageSaved
  if (outcome === 'failed') return strings.imageSaveFailed
  return null
}

/*
 * Carries out an action of the ViewModel, resolving to the notice it ends with. The share sheet and the composer share
 * the text and the card from the click itself (Safari refuses a share that comes later), so "share_text" and
 * "share_image", which the ViewModel sends once it has tracked the share, need nothing more here.
 */
export function runShareVerseAction(action: ShareVerseAction, strings: ShareVerseMessages): string | null {
  if (action.kind === 'save_image' && action.imageBytes != null && action.fileName != null) {
    // Why: as the Compose web app's FileKit download, which says saved once the browser takes the file.
    return downloadImage(action.imageBytes, action.fileName) ? strings.imageSaved : strings.imageSaveFailed
  }
  if (action.kind === 'photo_load_failed') return strings.photoLoadFailed
  // Why: the web offers no photo background (see ShareVerseImageContent), so it never asks for the picker.
  return null
}

/*
 * Why: the share sheet and the image composer share their ViewModel's actions: saving the card, a photo that failed to
 * open, and the notices those end with, on the app's snackbar (drawn inside the open dialog), as the Compose sheets show
 * them on theirs.
 */
export function useShareVerseActions(presenter: ShareVerseActionSource | null): void {
  const { shareVerse: strings } = useMessages()
  const showMessage = useRootSnackbar()
  useAction<ShareVerseActionSource, ShareVerseAction>(
    presenter,
    (p, onAction) => p.observeAction(onAction),
    (action) => {
      const message = runShareVerseAction(action, strings)
      if (message !== null) showMessage(message)
    },
  )
}
