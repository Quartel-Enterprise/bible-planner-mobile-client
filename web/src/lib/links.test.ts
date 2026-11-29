import { afterEach, describe, expect, it, vi } from 'vitest'

import { beginCopy, copyText, openExternalLink } from './links'

describe('openExternalLink', () => {
  afterEach(() => {
    vi.restoreAllMocks()
  })

  it('opens a web page in a new tab without a handle back to the app', () => {
    const open = vi.spyOn(window, 'open').mockReturnValue(null)

    openExternalLink('https://example.com/privacy')

    expect(open).toHaveBeenCalledWith('https://example.com/privacy', '_blank', 'noopener,noreferrer')
  })

  it('hands a mailto link to the email app instead of a new tab', () => {
    const open = vi.spyOn(window, 'open').mockReturnValue(null)
    const assign = vi.fn<(url: string) => void>()
    vi.spyOn(window, 'location', 'get').mockReturnValue({ assign } as unknown as Location)

    openExternalLink('mailto:support@example.com?subject=Help')

    expect(assign).toHaveBeenCalledWith('mailto:support@example.com?subject=Help')
    expect(open).not.toHaveBeenCalled()
  })
})

describe('copyText', () => {
  afterEach(() => {
    vi.unstubAllGlobals()
    vi.restoreAllMocks()
  })

  it('writes the text to the clipboard and says it did', async () => {
    const writeText = vi.fn<(text: string) => Promise<void>>().mockResolvedValue()
    vi.stubGlobal('navigator', { clipboard: { writeText } })

    const copied = await copyText('support@example.com')

    expect(writeText).toHaveBeenCalledWith('support@example.com')
    expect(copied).toBe(true)
  })

  it('logs and says it failed where the page has no clipboard', async () => {
    vi.stubGlobal('navigator', {})
    const log = vi.spyOn(console, 'error').mockImplementation(() => undefined)

    await expect(copyText('support@example.com')).resolves.toBe(false)
    expect(log).toHaveBeenCalledOnce()
  })

  it('logs a refused copy and says it failed', async () => {
    const error = new Error('denied')
    vi.stubGlobal('navigator', { clipboard: { writeText: () => Promise.reject(error) } })
    const log = vi.spyOn(console, 'error').mockImplementation(() => undefined)

    await expect(copyText('support@example.com')).resolves.toBe(false)

    expect(log).toHaveBeenCalledWith('Copying to the clipboard failed', error)
  })
})

describe('beginCopy', () => {
  class FakeClipboardItem {
    constructor(readonly items: Record<string, Promise<Blob>>) {}
  }

  afterEach(() => {
    vi.unstubAllGlobals()
    vi.restoreAllMocks()
  })

  function stubClipboard(write: (items: FakeClipboardItem[]) => Promise<void>) {
    const writeText = vi.fn<(text: string) => Promise<void>>().mockResolvedValue()
    const spy = vi.fn(write)
    vi.stubGlobal('ClipboardItem', FakeClipboardItem)
    vi.stubGlobal('navigator', { clipboard: { write: spy, writeText } })
    return { write: spy, writeText }
  }

  it('starts the write at once, before the text comes, and copies the text once it does', async () => {
    let written: Promise<Blob> | undefined
    const { write, writeText } = stubClipboard(async (items) => {
      written = items[0]?.items['text/plain']
      await written
    })

    const copy = beginCopy()
    expect(write).toHaveBeenCalledOnce()
    const copied = copy.complete('Genesis 1:1')

    await expect(copied).resolves.toBe(true)
    await expect(written?.then((blob) => blob.text())).resolves.toBe('Genesis 1:1')
    expect(writeText).not.toHaveBeenCalled()
  })

  it('logs a refused write and says it failed', async () => {
    const error = new Error('denied')
    stubClipboard(() => Promise.reject(error))
    const log = vi.spyOn(console, 'error').mockImplementation(() => undefined)

    await expect(beginCopy().complete('Genesis 1:1')).resolves.toBe(false)

    expect(log).toHaveBeenCalledWith('Copying to the clipboard failed', error)
  })

  it('gives up the write quietly when the text never comes', async () => {
    let written: Promise<Blob> | undefined
    stubClipboard(async (items) => {
      written = items[0]?.items['text/plain']
      await written
    })
    const log = vi.spyOn(console, 'error').mockImplementation(() => undefined)

    beginCopy().cancel()

    await expect(written).rejects.toThrow()
    await Promise.resolve()
    expect(log).not.toHaveBeenCalled()
  })

  it('copies with writeText when the text comes on a browser without ClipboardItem', async () => {
    const writeText = vi.fn<(text: string) => Promise<void>>().mockResolvedValue()
    vi.stubGlobal('ClipboardItem', undefined)
    vi.stubGlobal('navigator', { clipboard: { writeText } })

    const copy = beginCopy()
    expect(writeText).not.toHaveBeenCalled()

    await expect(copy.complete('Genesis 1:1')).resolves.toBe(true)
    expect(writeText).toHaveBeenCalledWith('Genesis 1:1')
  })
})
