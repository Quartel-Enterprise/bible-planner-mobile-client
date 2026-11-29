import { useAction } from '@/bridge/usePresenter'
import type { Watch } from '@/bridge/usePresenter'
import { useRootSnackbar } from '@/components/RootSnackbar'
import { useMessages } from '@/i18n/I18nProvider'
import type { ShareVerseMessages } from '@/i18n/messages'
import type { ShareVerseAction } from './model'
import { downloadImage, shareImage, shareText, type ShareOutcome } from './sharing'

/** What the presenter offers for its actions: ShareVersePresenter, or a test's fake. */
export interface ShareVerseActionSource {
  observeAction(onAction: (action: ShareVerseAction) => void): Watch
}

/** The notice a share ends with, null for none: a share the browser did itself, or one the user cancelled. */
export function shareOutcomeMessage(outcome: ShareOutcome, strings: ShareVerseMessages): string | null {
  if (outcome === 'copied') return strings.copied
  if (outcome === 'downloaded') return strings.imageSaved
  return null
}

/** Carries out an action of the ViewModel, resolving to the notice it ends with. */
export async function runShareVerseAction(
  action: ShareVerseAction,
  strings: ShareVerseMessages,
): Promise<string | null> {
  if (action.kind === 'share_text' && action.text != null) {
    return shareOutcomeMessage(await shareText(action.text), strings)
  }
  if (action.kind === 'share_image' && action.imageBytes != null) {
    const outcome = await shareImage(action.imageBytes, action.text ?? '')
    return outcome === 'failed' ? strings.imageSaveFailed : shareOutcomeMessage(outcome, strings)
  }
  if (action.kind === 'save_image' && action.imageBytes != null && action.fileName != null) {
    // Why: as the Compose web app's FileKit download, which says saved once the browser takes the file.
    return downloadImage(action.imageBytes, action.fileName) ? strings.imageSaved : strings.imageSaveFailed
  }
  if (action.kind === 'photo_load_failed') return strings.photoLoadFailed
  // Why: the web offers no photo background (see ShareVerseImageContent), so it never asks for the picker.
  return null
}

/*
 * Why: the share sheet and the image composer share their ViewModel's actions: sharing the text or the card, saving the
 * card, and the notices those end with, on the app's snackbar (drawn inside the open dialog), as the Compose sheets show
 * them on theirs.
 */
export function useShareVerseActions(presenter: ShareVerseActionSource | null): void {
  const { shareVerse: strings } = useMessages()
  const showMessage = useRootSnackbar()
  useAction<ShareVerseActionSource, ShareVerseAction>(
    presenter,
    (p, onAction) => p.observeAction(onAction),
    (action) => {
      void runShareVerseAction(action, strings).then((message) => {
        if (message !== null) showMessage(message)
      })
    },
  )
}
