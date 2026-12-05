import { describe, expect, it } from 'vitest'

import { messages } from '@/i18n/messages'
import {
  downloadButtonText,
  downloadStatusText,
  highlightBackground,
  megabytesText,
  percentText,
  studyBadgeText,
} from './format'
import { aMissingChapter } from './testData'

const strings = messages.en.read

describe('highlightBackground', () => {
  it('draws a preset with its swatch and opacity', () => {
    expect(highlightBackground('yellow')).toBe('rgb(224 204 48 / 0.35)')
    expect(highlightBackground('teal')).toBe('rgb(38 198 218 / 0.3)')
  })

  it('draws a custom color from its hue and lightness', () => {
    expect(highlightBackground('c:200:60')).toBe('hsl(200 80% 60% / 0.35)')
  })

  it('reads a custom key with any integer, as HighlightColor does, and clamps it', () => {
    expect(highlightBackground('c:1000:-5')).toBe('hsl(360 80% 0% / 0.35)')
    expect(highlightBackground('c:+20:0150')).toBe('hsl(20 80% 100% / 0.35)')
  })

  it('leaves an unknown key undrawn', () => {
    expect(highlightBackground('blue')).toBeNull()
    expect(highlightBackground('c:200')).toBeNull()
    expect(highlightBackground('c:2.5:60')).toBeNull()
  })
})

describe('sizes and progress', () => {
  it('writes megabytes with one decimal, rounded down, in the locale', () => {
    expect(megabytesText(5.27 * 1024 * 1024, 'en')).toBe('5.2 MB')
    expect(megabytesText(5.27 * 1024 * 1024, 'pt-BR')).toBe('5,2 MB')
  })

  it('writes the progress as a percentage with up to two decimals', () => {
    expect(percentText(0.42, 'en')).toBe('42%')
    expect(percentText(0.42567, 'en')).toBe('42.57%')
    expect(percentText(0.9996, 'en')).toBe('99.96%')
  })
})

describe('downloadStatusText', () => {
  it('is null unless the download is in progress', () => {
    expect(downloadStatusText(aMissingChapter(), strings, 'en')).toBeNull()
    expect(downloadStatusText(aMissingChapter({ downloadStatus: 'downloaded' }), strings, 'en')).toBeNull()
  })

  it('adds how much is downloaded when the size is known', () => {
    const missing = aMissingChapter({ downloadStatus: 'paused', progress: 0.5, versionSizeInBytes: 10 * 1024 * 1024 })

    expect(downloadStatusText(missing, strings, 'en')).toBe('Paused 50% · 5.0 MB of 10.0 MB')
  })
})

describe('downloadButtonText', () => {
  it('offers to download, with the size when known, to resume a paused one, and nothing while downloading', () => {
    expect(downloadButtonText(aMissingChapter(), strings, 'en')).toBe('Download')
    expect(downloadButtonText(aMissingChapter({ versionSizeInBytes: 1024 * 1024 }), strings, 'en')).toBe(
      'Download (1.0 MB)',
    )
    expect(downloadButtonText(aMissingChapter({ downloadStatus: 'paused' }), strings, 'en')).toBe('Resume download')
    expect(downloadButtonText(aMissingChapter({ downloadStatus: 'downloading' }), strings, 'en')).toBeNull()
  })
})

describe('studyBadgeText', () => {
  const chapter = { bookId: 'GEN', chapterNumber: 2 }
  const study = messages.en.study

  it('words the badge of the chapter it is for', () => {
    expect(studyBadgeText([{ ...chapter, kind: 'free', freeLeft: 3 }], chapter, study)).toBe('3 free')
    expect(studyBadgeText([{ ...chapter, kind: 'pro', freeLeft: 0 }], chapter, study)).toBe('PRO')
    expect(studyBadgeText([{ ...chapter, kind: 'generated', freeLeft: 0 }], chapter, study)).toBe('Generated')
  })

  it('picks each chapter its own badge out of several', () => {
    const badges = [
      { bookId: 'GEN', chapterNumber: 1, kind: 'generated', freeLeft: 0 },
      { ...chapter, kind: 'free', freeLeft: 2 },
    ]

    expect(studyBadgeText(badges, { bookId: 'GEN', chapterNumber: 1 }, study)).toBe('Generated')
    expect(studyBadgeText(badges, chapter, study)).toBe('2 free')
    expect(studyBadgeText(badges, { bookId: 'GEN', chapterNumber: 3 }, study)).toBeNull()
  })

  it('says nothing for another chapter, without a badge, or for a kind it does not know', () => {
    const badge = { ...chapter, kind: 'free', freeLeft: 3 }

    expect(studyBadgeText([badge], { bookId: 'GEN', chapterNumber: 1 }, study)).toBeNull()
    expect(studyBadgeText([badge], { bookId: 'EXO', chapterNumber: 2 }, study)).toBeNull()
    expect(studyBadgeText([], chapter, study)).toBeNull()
    expect(studyBadgeText([{ ...chapter, kind: 'later', freeLeft: 0 }], chapter, study)).toBeNull()
  })
})
