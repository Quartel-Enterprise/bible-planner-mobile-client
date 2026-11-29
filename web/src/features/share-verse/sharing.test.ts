import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { downloadImage, shareImage, shareText } from './sharing'

const share = vi.fn<(data: ShareData) => Promise<void>>()
const canShare = vi.fn<(data: ShareData) => boolean>()

function setShareApi(isAvailable: boolean) {
  Object.defineProperty(navigator, 'share', { value: isAvailable ? share : undefined, configurable: true })
  Object.defineProperty(navigator, 'canShare', { value: isAvailable ? canShare : undefined, configurable: true })
}

let clicked: HTMLAnchorElement[] = []
const revokeObjectURL = vi.fn<(url: string) => void>()

beforeEach(() => {
  share.mockReset().mockResolvedValue(undefined)
  canShare.mockReset().mockReturnValue(true)
  clicked = []
  revokeObjectURL.mockReset()
  vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(function (this: HTMLAnchorElement) {
    clicked.push(this)
  })
  URL.createObjectURL = vi.fn(() => 'blob:card')
  URL.revokeObjectURL = revokeObjectURL
  vi.spyOn(console, 'error').mockImplementation(() => undefined)
})

afterEach(() => {
  setShareApi(false)
  vi.restoreAllMocks()
})

describe('shareText', () => {
  it('shares through the browser where it can', async () => {
    setShareApi(true)
    const copy = vi.fn<(text: string) => Promise<boolean>>()

    expect(await shareText('John 3:16 KJV\nFor God', copy)).toBe('shared')
    expect(share).toHaveBeenCalledWith({ text: 'John 3:16 KJV\nFor God' })
    expect(copy).not.toHaveBeenCalled()
  })

  it('leaves a share the user cancels as it is', async () => {
    setShareApi(true)
    share.mockRejectedValue(new DOMException('Cancelled', 'AbortError'))
    const copy = vi.fn<(text: string) => Promise<boolean>>()

    expect(await shareText('text', copy)).toBe('cancelled')
    expect(copy).not.toHaveBeenCalled()
  })

  it('copies the text where the browser has no share or refuses it', async () => {
    const copy = vi.fn<(text: string) => Promise<boolean>>().mockResolvedValue(true)
    setShareApi(false)
    expect(await shareText('text', copy)).toBe('copied')

    setShareApi(true)
    share.mockRejectedValue(new DOMException('No gesture', 'NotAllowedError'))
    expect(await shareText('text', copy)).toBe('copied')

    copy.mockResolvedValue(false)
    expect(await shareText('text', copy)).toBe('failed')
  })

  it('shares, or copies where it cannot share, within the call, before anything is awaited', () => {
    const copy = vi.fn<(text: string) => Promise<boolean>>().mockResolvedValue(true)
    setShareApi(true)
    void shareText('text', copy)
    expect(share).toHaveBeenCalledOnce()

    setShareApi(false)
    void shareText('text', copy)
    expect(copy).toHaveBeenCalledWith('text')
  })
})

describe('shareImage', () => {
  it('shares the PNG under the file name with the text where the browser shares files', async () => {
    setShareApi(true)

    expect(await shareImage(new Int8Array([1, 2]), 'John 3:16', 'bible_planner_john_3_16.png')).toBe('shared')
    const data = share.mock.calls[0]?.[0]
    expect(data?.text).toBe('John 3:16')
    expect(data?.files?.[0]?.name).toBe('bible_planner_john_3_16.png')
    expect(data?.files?.[0]?.type).toBe('image/png')
  })

  it('downloads the PNG under the same file name where the browser cannot share files', async () => {
    setShareApi(true)
    canShare.mockReturnValue(false)

    expect(await shareImage(new Int8Array([1, 2]), 'John 3:16', 'bible_planner_john_3_16.png')).toBe('downloaded')
    expect(share).not.toHaveBeenCalled()
    expect(clicked[0]?.download).toBe('bible_planner_john_3_16.png')
  })

  it('downloads it when the browser refuses the share, and fails when the download fails too', async () => {
    setShareApi(true)
    share.mockRejectedValue(new DOMException('No gesture', 'NotAllowedError'))
    expect(await shareImage(new Int8Array([1]), 'text', 'card.png')).toBe('downloaded')

    URL.createObjectURL = vi.fn(() => {
      throw new Error('No blobs')
    })
    expect(await shareImage(new Int8Array([1]), 'text', 'card.png')).toBe('failed')
  })

  it('opens the share sheet within the call, before anything is awaited', () => {
    setShareApi(true)

    void shareImage(new Int8Array([1]), 'text', 'card.png')

    expect(share).toHaveBeenCalledOnce()
  })
})

describe('downloadImage', () => {
  it('downloads under the file name, releasing the previous download URL', () => {
    expect(downloadImage(new Int8Array([1]), 'bible_planner_john_3_16.png')).toBe(true)
    expect(downloadImage(new Int8Array([2]), 'other.png')).toBe(true)

    expect(clicked.map((link) => link.download)).toEqual(['bible_planner_john_3_16.png', 'other.png'])
    expect(clicked[0]?.href).toBe('blob:card')
    expect(revokeObjectURL).toHaveBeenCalledWith('blob:card')
    expect(document.querySelector('a')).toBeNull()
  })

  it('says it failed when the browser cannot make the file', () => {
    URL.createObjectURL = vi.fn(() => {
      throw new Error('No blobs')
    })

    expect(downloadImage(new Int8Array([1]), 'card.png')).toBe(false)
  })
})
