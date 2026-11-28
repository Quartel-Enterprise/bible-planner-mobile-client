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
 * Copies text the ViewModel hands over; a browser that refuses (no permission) logs it. On an insecure page
 * navigator.clipboard is undefined, and a throw here would end the presenter's watch for the rest of the sheet.
 */
export function copyText(text: string) {
  const clipboard = navigator.clipboard as Clipboard | undefined
  if (!clipboard) {
    console.error('Copying to the clipboard failed', new Error('The clipboard is not available on this page'))
    return
  }
  clipboard.writeText(text).catch((error: unknown) => {
    console.error('Copying to the clipboard failed', error)
  })
}
