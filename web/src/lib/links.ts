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
