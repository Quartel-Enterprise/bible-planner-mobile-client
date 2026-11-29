import { beforeEach, describe, expect, it, vi } from 'vitest'

import { messages } from '@/i18n/messages'
import type { ShareVerseAction } from './model'
import { runShareVerseAction } from './useShareVerseActions'

const sharing = vi.hoisted(() => ({
  shareText: vi.fn(),
  shareImage: vi.fn(),
  downloadImage: vi.fn(),
}))

vi.mock('./sharing', () => sharing)

const strings = messages.en.shareVerse

function anAction(overrides: Partial<ShareVerseAction>): ShareVerseAction {
  return { kind: 'share_text', text: null, imageBytes: null, fileName: null, ...overrides }
}

beforeEach(() => {
  sharing.shareText.mockReset()
  sharing.shareImage.mockReset()
  sharing.downloadImage.mockReset()
})

describe('runShareVerseAction', () => {
  it('shares the text, saying copied only when it fell back to the clipboard', async () => {
    sharing.shareText.mockResolvedValueOnce('copied').mockResolvedValueOnce('shared')

    expect(await runShareVerseAction(anAction({ text: 'John 3:16' }), strings)).toBe('Copied to the clipboard')
    expect(await runShareVerseAction(anAction({ text: 'John 3:16' }), strings)).toBeNull()
    expect(sharing.shareText).toHaveBeenCalledWith('John 3:16')
  })

  it('shares the image, saying saved when it was downloaded instead and failed when neither worked', async () => {
    const bytes = new Int8Array([1])
    sharing.shareImage
      .mockResolvedValueOnce('downloaded')
      .mockResolvedValueOnce('failed')
      .mockResolvedValueOnce('cancelled')
    const action = anAction({ kind: 'share_image', text: 'John 3:16', imageBytes: bytes })

    expect(await runShareVerseAction(action, strings)).toBe('Image saved')
    expect(await runShareVerseAction(action, strings)).toBe("Couldn't save the image")
    expect(await runShareVerseAction(action, strings)).toBeNull()
    expect(sharing.shareImage).toHaveBeenCalledWith(bytes, 'John 3:16')
  })

  it('saves the image under the ViewModel file name', async () => {
    const bytes = new Int8Array([1])
    sharing.downloadImage.mockReturnValueOnce(true).mockReturnValueOnce(false)
    const action = anAction({ kind: 'save_image', imageBytes: bytes, fileName: 'bible_planner_john_3_16.png' })

    expect(await runShareVerseAction(action, strings)).toBe('Image saved')
    expect(await runShareVerseAction(action, strings)).toBe("Couldn't save the image")
    expect(sharing.downloadImage).toHaveBeenCalledWith(bytes, 'bible_planner_john_3_16.png')
  })

  it('reports a photo that failed to open, and ignores the picker the web never offers', async () => {
    expect(await runShareVerseAction(anAction({ kind: 'photo_load_failed' }), strings)).toBe("Couldn't open this photo")
    expect(await runShareVerseAction(anAction({ kind: 'launch_photo_picker' }), strings)).toBeNull()
  })
})
