import { afterEach, describe, expect, it, vi } from 'vitest'

import { copyText, openExternalLink } from './links'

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

  it('writes the text to the clipboard', () => {
    const writeText = vi.fn<(text: string) => Promise<void>>().mockResolvedValue()
    vi.stubGlobal('navigator', { clipboard: { writeText } })

    copyText('support@example.com')

    expect(writeText).toHaveBeenCalledWith('support@example.com')
  })

  it('logs instead of throwing where the page has no clipboard', () => {
    vi.stubGlobal('navigator', {})
    const log = vi.spyOn(console, 'error').mockImplementation(() => undefined)

    expect(() => {
      copyText('support@example.com')
    }).not.toThrow()
    expect(log).toHaveBeenCalledOnce()
  })

  it('logs a refused copy instead of throwing', async () => {
    const error = new Error('denied')
    vi.stubGlobal('navigator', { clipboard: { writeText: () => Promise.reject(error) } })
    const log = vi.spyOn(console, 'error').mockImplementation(() => undefined)

    copyText('support@example.com')
    await Promise.resolve()
    await Promise.resolve()

    expect(log).toHaveBeenCalledWith('Copying to the clipboard failed', error)
  })
})
