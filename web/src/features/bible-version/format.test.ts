import { describe, expect, it } from 'vitest'

import { messages } from '@/i18n/messages'
import { abbreviation, languageName, megabytesText, statusText } from './format'
import { aVersion } from './testData'

const en = messages.en.bibleVersion

describe('megabytesText', () => {
  it('writes megabytes with one truncated decimal, in the locale', () => {
    expect(megabytesText(4_560_000, en)).toBe('4.5 MB')
    expect(megabytesText(999_999, en)).toBe('0.9 MB')
    expect(megabytesText(12_000_000, messages['pt-BR'].bibleVersion)).toBe('12,0 MB')
  })
})

describe('statusText', () => {
  it('offers a download with the size, or without one when it is unknown', () => {
    expect(statusText(aVersion(), en)).toBe('4.5 MB')
    expect(statusText(aVersion({ sizeInBytes: null }), en)).toBe('Tap to download')
  })

  it('shows the progress of a download and how much of the size it has', () => {
    const downloading = aVersion({
      downloadStatus: 'downloading',
      progress: 0.425,
      progressText: '42.5',
      sizeInBytes: 10_000_000,
      downloadedBytes: 4_250_000,
    })

    expect(statusText(downloading, en)).toBe('Downloading 42.5% · 4.2 MB of 10.0 MB')
    expect(statusText({ ...downloading, downloadStatus: 'paused', sizeInBytes: null, downloadedBytes: null }, en)).toBe(
      'Paused 42.5%',
    )
  })

  it('tells a downloaded version from one with an update', () => {
    expect(statusText(aVersion({ downloadStatus: 'downloaded' }), en)).toBe('Downloaded · 4.5 MB')
    expect(statusText(aVersion({ downloadStatus: 'downloaded', hasPendingUpdate: true, sizeInBytes: null }), en)).toBe(
      'Update available',
    )
  })
})

describe('languageName', () => {
  it('names the known languages and shows an unknown one as itself', () => {
    expect(languageName('pt-BR', messages.en.languageNames)).toBe('Portuguese (Brazil)')
    expect(languageName('fr', messages.en.languageNames)).toBe('fr')
  })
})

describe('abbreviation', () => {
  it('takes the first three letters of the id, upper case', () => {
    expect(abbreviation('nvi2023')).toBe('NVI')
  })
})
