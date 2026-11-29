import { afterEach, describe, expect, it, vi } from 'vitest'

import { canShare, pngDataUrl, shareQrCode } from './share'

const image = new Uint8Array([137, 80, 78, 71])

function stubShare(share: (data: ShareData) => Promise<void>, canShareFiles?: boolean) {
  const shareMock = vi.fn(share)
  vi.stubGlobal('navigator', {
    share: shareMock,
    ...(canShareFiles === undefined ? {} : { canShare: vi.fn(() => canShareFiles) }),
  })
  return shareMock
}

afterEach(() => {
  vi.unstubAllGlobals()
  vi.restoreAllMocks()
})

describe('pngDataUrl', () => {
  it('encodes the image as a PNG data URL', () => {
    expect(pngDataUrl(image)).toBe('data:image/png;base64,iVBORw==')
  })
})

describe('canShare', () => {
  it('tells whether the browser has a share sheet', () => {
    stubShare(() => Promise.resolve())
    expect(canShare()).toBe(true)
    vi.stubGlobal('navigator', {})
    expect(canShare()).toBe(false)
  })
})

describe('shareQrCode', () => {
  it('shares the image with the message where the browser takes files', async () => {
    const share = stubShare(() => Promise.resolve(), true)

    await shareQrCode('Support us', image)

    const data = share.mock.calls[0]?.[0]
    expect(data?.text).toBe('Support us')
    expect(data?.files?.[0]?.name).toBe('pix-qr-code.png')
  })

  it('shares the message alone where it doesn’t, or without the image', async () => {
    const share = stubShare(() => Promise.resolve(), false)

    await shareQrCode('Support us', image)
    await shareQrCode('Support us', null)

    expect(share.mock.calls).toEqual([[{ text: 'Support us' }], [{ text: 'Support us' }]])
  })

  it('takes a closed share sheet as no error, and logs a failure', async () => {
    const error = vi.spyOn(console, 'error').mockImplementation(() => undefined)
    stubShare(() => Promise.reject(new DOMException('closed', 'AbortError')))
    await shareQrCode('Support us', null)
    expect(error).not.toHaveBeenCalled()

    stubShare(() => Promise.reject(new Error('denied')))
    await shareQrCode('Support us', null)
    expect(error).toHaveBeenCalledOnce()
  })
})
