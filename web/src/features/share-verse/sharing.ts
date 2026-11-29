import { copyText } from '@/lib/links'

/*
 * Why: the ViewModel hands over what to share, and the platform shares it (shareContent on the other UIs). The web
 * shares through the Web Share API where the browser has it, and otherwise copies the text or downloads the image. A
 * share the user cancels (AbortError) is left as it is; one the browser refuses falls back like a missing API.
 */

/** What a share ended in: shared, copied (the text, without the Web Share API), downloaded (the image), or nothing. */
export type ShareOutcome = 'shared' | 'copied' | 'downloaded' | 'cancelled' | 'failed'

const SHARED_IMAGE_NAME = 'bible_planner.png'
const PNG_TYPE = 'image/png'

/*
 * Why: a cancelled share (AbortError) and a tap while the browser's share sheet is still open (InvalidStateError) both
 * leave things as they are, instead of copying the text or downloading the image behind that sheet.
 */
function isAbort(error: unknown): boolean {
  return error instanceof DOMException && (error.name === 'AbortError' || error.name === 'InvalidStateError')
}

async function tryShare(data: ShareData): Promise<'shared' | 'cancelled' | 'unavailable'> {
  if (typeof navigator.share !== 'function') return 'unavailable'
  if (typeof navigator.canShare === 'function' && !navigator.canShare(data)) return 'unavailable'
  try {
    await navigator.share(data)
    return 'shared'
  } catch (error: unknown) {
    if (isAbort(error)) return 'cancelled'
    console.error('Sharing failed', error)
    return 'unavailable'
  }
}

/** Shares the passage's text, or copies it where the browser can't share. */
export async function shareText(
  text: string,
  copy: (text: string) => Promise<boolean> = copyText,
): Promise<ShareOutcome> {
  const shared = await tryShare({ text })
  if (shared !== 'unavailable') return shared
  return (await copy(text)) ? 'copied' : 'failed'
}

function toUint8Array(imageBytes: Int8Array): Uint8Array<ArrayBuffer> {
  return new Uint8Array(imageBytes.buffer as ArrayBuffer, imageBytes.byteOffset, imageBytes.byteLength)
}

// Why: a download may still read its URL after the click returns, so each one is released when the next one starts.
let lastDownloadUrl: string | null = null

/** Saves the PNG under fileName through the browser's download, returning whether it started. */
export function downloadImage(imageBytes: Int8Array, fileName: string): boolean {
  try {
    if (lastDownloadUrl !== null) URL.revokeObjectURL(lastDownloadUrl)
    const url = URL.createObjectURL(new Blob([toUint8Array(imageBytes)], { type: PNG_TYPE }))
    lastDownloadUrl = url
    const link = document.createElement('a')
    link.href = url
    link.download = fileName
    link.rel = 'noopener'
    document.body.append(link)
    link.click()
    link.remove()
    return true
  } catch (error: unknown) {
    console.error('Saving the image failed', error)
    return false
  }
}

/** Shares the card's PNG with the passage's text, or downloads the PNG where the browser can't share files. */
export async function shareImage(imageBytes: Int8Array, text: string): Promise<ShareOutcome> {
  const file = new File([toUint8Array(imageBytes)], SHARED_IMAGE_NAME, { type: PNG_TYPE })
  const shared = await tryShare({ files: [file], text })
  if (shared !== 'unavailable') return shared
  return downloadImage(imageBytes, SHARED_IMAGE_NAME) ? 'downloaded' : 'failed'
}
