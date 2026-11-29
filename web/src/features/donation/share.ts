/** The image of the PIX QR code, as a file the Web Share API can hand to another app. */
function qrCodeFile(image: Uint8Array): File {
  // Why: a copy, backed by a plain ArrayBuffer as a File part must be.
  return new File([new Uint8Array(image)], 'pix-qr-code.png', { type: 'image/png' })
}

/*
 * Why: a data URL needs no revoking, so the image survives StrictMode's second effect run, and the QR code is a few
 * kilobytes. Encoded in chunks, so no call gets more arguments than the engine takes.
 */
export function pngDataUrl(image: Uint8Array): string {
  const chunkSize = 0x8000
  let binary = ''
  for (let start = 0; start < image.length; start += chunkSize) {
    binary += String.fromCharCode(...image.subarray(start, start + chunkSize))
  }
  return `data:image/png;base64,${btoa(binary)}`
}

/** Whether the browser can open its share sheet at all; without it the dialog offers no share button. */
export function canShare(): boolean {
  return typeof navigator.share === 'function'
}

/*
 * Why: the other UIs share the QR code's image with the message through the system share sheet; the web does the same
 * through the Web Share API, with the image where the browser takes files and the message alone otherwise. Closing the
 * share sheet rejects, which is no error.
 */
export async function shareQrCode(message: string, image: Uint8Array | null): Promise<void> {
  const files = image ? [qrCodeFile(image)] : []
  const canShareFiles = files.length > 0 && typeof navigator.canShare === 'function' && navigator.canShare({ files })
  const data: ShareData = canShareFiles ? { text: message, files } : { text: message }
  try {
    await navigator.share(data)
  } catch (error: unknown) {
    if (error instanceof DOMException && error.name === 'AbortError') return
    console.error('Sharing the PIX QR code failed', error)
  }
}
