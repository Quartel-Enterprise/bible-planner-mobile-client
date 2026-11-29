import { copyText } from '@/lib/links'

/*
 * Why: the ViewModel hands over what to share, and the platform shares it (shareContent on the other UIs). The web
 * shares through the Web Share API where the browser has it, and otherwise copies the text or downloads the image. A
 * share the user cancels (AbortError) is left as it is; one the browser refuses falls back like a missing API. The web
 * shares from the click itself, with the text and the card ready beforehand, so it leaves the ViewModel's share actions
 * alone (see useShareVerseActions).
 */

/** What a share ended in: shared, copied (the text, without the Web Share API), downloaded (the image), or nothing. */
export type ShareOutcome = 'shared' | 'copied' | 'downloaded' | 'cancelled' | 'failed'

const PNG_TYPE = 'image/png'

/*
 * Why: a cancelled share (AbortError) and a tap while the browser's share sheet is still open (InvalidStateError) both
 * leave things as they are, instead of copying the text or downloading the image behind that sheet.
 */
function isAbort(error: unknown): boolean {
  return error instanceof DOMException && (error.name === 'AbortError' || error.name === 'InvalidStateError')
}

/*
 * Why: Safari only lets a share (and a clipboard write) through while the click that asked for it is still running, so
 * the check and the call happen synchronously in that click, and the fallback runs right away where there is no share.
 */
function canShareData(data: ShareData): boolean {
  if (typeof navigator.share !== 'function') return false
  return typeof navigator.canShare !== 'function' || navigator.canShare(data)
}

async function share(data: ShareData): Promise<'shared' | 'cancelled' | 'unavailable'> {
  try {
    await navigator.share(data)
    return 'shared'
  } catch (error: unknown) {
    if (isAbort(error)) return 'cancelled'
    console.error('Sharing failed', error)
    return 'unavailable'
  }
}

async function copyOutcome(copied: Promise<boolean>): Promise<ShareOutcome> {
  return (await copied) ? 'copied' : 'failed'
}

/** Shares the passage's text, or copies it where the browser can't share. Call it from the click itself. */
export function shareText(text: string, copy: (text: string) => Promise<boolean> = copyText): Promise<ShareOutcome> {
  const data: ShareData = { text }
  if (!canShareData(data)) return copyOutcome(copy(text))
  return share(data).then((shared) => (shared === 'unavailable' ? copyOutcome(copy(text)) : shared))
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

/**
 * Shares the card's PNG under fileName with the passage's text, or downloads it under the same name where the browser
 * can't share files. Call it from the click itself, with a PNG drawn beforehand.
 */
export function shareImage(imageBytes: Int8Array, text: string, fileName: string): Promise<ShareOutcome> {
  const file = new File([toUint8Array(imageBytes)], fileName, { type: PNG_TYPE })
  const download = (): ShareOutcome => (downloadImage(imageBytes, fileName) ? 'downloaded' : 'failed')
  const data: ShareData = { files: [file], text }
  if (!canShareData(data)) return Promise.resolve(download())
  return share(data).then((shared) => (shared === 'unavailable' ? download() : shared))
}
