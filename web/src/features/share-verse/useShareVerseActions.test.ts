import { beforeEach, describe, expect, it, vi } from 'vitest'

import { messages } from '@/i18n/messages'
import type { ShareVerseAction } from './model'
import { imageShareMessage, runShareVerseAction, textShareMessage } from './useShareVerseActions'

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
  it('leaves the text and image shares alone, which the web already made from the click', () => {
    const shareTextAction = anAction({ text: 'John 3:16' })
    const shareImageAction = anAction({ kind: 'share_image', text: 'John 3:16', imageBytes: new Int8Array([1]) })

    expect(runShareVerseAction(shareTextAction, strings)).toBeNull()
    expect(runShareVerseAction(shareImageAction, strings)).toBeNull()
    expect(sharing.shareText).not.toHaveBeenCalled()
    expect(sharing.shareImage).not.toHaveBeenCalled()
  })

  it('saves the image under the ViewModel file name', () => {
    const bytes = new Int8Array([1])
    sharing.downloadImage.mockReturnValueOnce(true).mockReturnValueOnce(false)
    const action = anAction({ kind: 'save_image', imageBytes: bytes, fileName: 'bible_planner_john_3_16.png' })

    expect(runShareVerseAction(action, strings)).toBe('Image saved')
    expect(runShareVerseAction(action, strings)).toBe("Couldn't save the image")
    expect(sharing.downloadImage).toHaveBeenCalledWith(bytes, 'bible_planner_john_3_16.png')
  })

  it('reports a photo that failed to open, and ignores the picker the web never offers', () => {
    expect(runShareVerseAction(anAction({ kind: 'photo_load_failed' }), strings)).toBe("Couldn't open this photo")
    expect(runShareVerseAction(anAction({ kind: 'launch_photo_picker' }), strings)).toBeNull()
  })
})

describe('textShareMessage', () => {
  it('says copied after the clipboard fallback and failed when nothing took the text', () => {
    expect(textShareMessage('copied', strings)).toBe('Copied to the clipboard')
    expect(textShareMessage('failed', strings)).toBe("Couldn't share the text")
    expect(textShareMessage('shared', strings)).toBeNull()
    expect(textShareMessage('cancelled', strings)).toBeNull()
  })
})

describe('imageShareMessage', () => {
  it('says saved after the download fallback and failed when that failed too', () => {
    expect(imageShareMessage('downloaded', strings)).toBe('Image saved')
    expect(imageShareMessage('failed', strings)).toBe("Couldn't save the image")
    expect(imageShareMessage('shared', strings)).toBeNull()
    expect(imageShareMessage('cancelled', strings)).toBeNull()
  })
})
