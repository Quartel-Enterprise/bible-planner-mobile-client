/*
 * Why: the ViewModels hand over links to open (a legal page, the store, a support email). A web page opens in a new
 * tab, without giving it a handle back to the app; a mailto: link goes to the email app, which a new tab would leave
 * as an empty page.
 */
export function openExternalLink(url: string) {
  if (url.startsWith('mailto:')) {
    window.location.assign(url)
    return
  }
  window.open(url, '_blank', 'noopener,noreferrer')
}

/*
 * Copies text the ViewModel hands over, resolving to whether the browser copied it, so a screen says "copied" only then.
 * A browser that refuses (no permission) logs it. On an insecure page navigator.clipboard is undefined, and a throw
 * here would end the presenter's watch for the rest of the sheet.
 */
export async function copyText(text: string): Promise<boolean> {
  const clipboard = navigator.clipboard as Clipboard | undefined
  if (!clipboard) {
    console.error('Copying to the clipboard failed', new Error('The clipboard is not available on this page'))
    return false
  }
  try {
    await clipboard.writeText(text)
    return true
  } catch (error: unknown) {
    console.error('Copying to the clipboard failed', error)
    return false
  }
}

/** A clipboard write begun before its text is known. */
export interface PendingCopy {
  /** Hands over the text, resolving to whether the browser copied it. */
  complete(text: string): Promise<boolean>
  /** Gives the write up: the text will never come (the screen left). */
  cancel(): void
}

/*
 * Why: Safari only lets a page write to the clipboard during the user's click, and a ViewModel hands the text over
 * after an async round trip. So the write starts in the click with a ClipboardItem whose text is a promise, settled
 * once the text arrives. A browser without ClipboardItem copies with copyText when the text comes.
 */
export function beginCopy(): PendingCopy {
  const clipboard = navigator.clipboard as Clipboard | undefined
  if (typeof ClipboardItem === 'undefined' || typeof clipboard?.write !== 'function') {
    return { complete: copyText, cancel: () => undefined }
  }
  let isCancelled = false
  const settleText: { resolve: (text: string) => void; reject: (reason: Error) => void } = {
    resolve: () => undefined,
    reject: () => undefined,
  }
  const text = new Promise<string>((resolve, reject) => {
    settleText.resolve = resolve
    settleText.reject = reject
  })
  const blob = text.then((value) => new Blob([value], { type: 'text/plain' }))
  const written = clipboard
    .write([new ClipboardItem({ 'text/plain': blob })])
    .then(() => true)
    .catch((error: unknown) => {
      if (!isCancelled) console.error('Copying to the clipboard failed', error)
      return false
    })
  return {
    complete: (value) => {
      settleText.resolve(value)
      return written
    },
    cancel: () => {
      isCancelled = true
      settleText.reject(new Error('The copy was given up'))
    },
  }
}
