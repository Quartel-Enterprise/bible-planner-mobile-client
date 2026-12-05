import { describe, expect, it } from 'vitest'

import { messages } from '@/i18n/messages'
import {
  accountSubtitle,
  accountTitle,
  annotationsSummaryText,
  bibleVersionSubtitle,
  initials,
  languageSubtitle,
  otherVersionsText,
  planStartDateSubtitle,
  profileMessageText,
  studySuggestionSubtitle,
  themeSubtitle,
} from './format'
import { aProfile, aSignedInAccount, aSummary, anAccount } from './testData'

const strings = messages.en.profile

describe('themeSubtitle', () => {
  it('names the theme with the color scheme it draws with', () => {
    expect(themeSubtitle(aProfile({ theme: 'system', colorScheme: 'high_contrast' }), strings)).toBe(
      'System Default • High Contrast',
    )
  })

  it('names the theme alone until the color scheme loads', () => {
    expect(themeSubtitle(aProfile({ theme: 'light', colorScheme: null }), strings)).toBe('Light')
  })

  it('has nothing while the theme loads', () => {
    expect(themeSubtitle(aProfile({ theme: null }), strings)).toBeNull()
  })
})

describe('languageSubtitle', () => {
  it('names the app language in the page language', () => {
    expect(languageSubtitle(aProfile({ language: 'pt-BR' }), messages.en)).toBe('Portuguese (Brazil)')
    expect(languageSubtitle(aProfile({ language: 'pt-BR' }), messages['pt-BR'])).toBe('Português (Brasil)')
  })

  it('has nothing while it loads or for a language the web lacks', () => {
    expect(languageSubtitle(aProfile({ language: null }), messages.en)).toBeNull()
    expect(languageSubtitle(aProfile({ language: 'fr' }), messages.en)).toBeNull()
  })
})

describe('bibleVersionSubtitle', () => {
  it('names the version, with its download progress while it downloads', () => {
    expect(bibleVersionSubtitle(aProfile({ bibleDownloadProgress: null }), 'en')).toBe('King James Version')
    expect(bibleVersionSubtitle(aProfile({ bibleDownloadProgress: 0.456 }), 'en')).toBe('King James Version (45%)')
    expect(bibleVersionSubtitle(aProfile({ bibleDownloadProgress: 0.996 }), 'en')).toBe('King James Version (99%)')
  })

  it('has nothing without a version', () => {
    expect(bibleVersionSubtitle(aProfile({ bibleVersionName: null }), 'en')).toBeNull()
  })
})

describe('planStartDateSubtitle', () => {
  it('formats the start date in the locale', () => {
    expect(planStartDateSubtitle(aProfile(), 'en', strings)).toBe('Jan 5, 2026')
  })

  it('says today when the plan starts today', () => {
    const state = aProfile({ planStartDate: '2026-03-01', currentDate: '2026-03-01' })

    expect(planStartDateSubtitle(state, 'en', strings)).toBe('Today, Mar 1, 2026')
  })

  it('has nothing without a start date', () => {
    expect(planStartDateSubtitle(aProfile({ planStartDate: null }), 'en', strings)).toBeNull()
  })
})

describe('studySuggestionSubtitle', () => {
  it('says whether the suggestion is on and how it shows', () => {
    expect(studySuggestionSubtitle(aProfile({ studySuggestion: 'dialog' }), strings)).toBe('Enabled · prominent notice')
    expect(studySuggestionSubtitle(aProfile({ studySuggestion: 'banner' }), strings)).toBe('Enabled · discreet banner')
    expect(studySuggestionSubtitle(aProfile({ studySuggestion: 'disabled' }), strings)).toBe('Disabled')
    expect(studySuggestionSubtitle(aProfile({ studySuggestion: null }), strings)).toBeNull()
  })
})

describe('annotations', () => {
  it('counts each kind with its plural', () => {
    expect(annotationsSummaryText(aSummary({ highlightCount: 1, savedCount: 2, noteCount: 3 }), strings)).toBe(
      '1 highlight · 2 saved · 3 notes',
    )
  })

  it('says what the screen holds when there are no annotations', () => {
    expect(annotationsSummaryText(aSummary({ highlightCount: 0, savedCount: 0, noteCount: 0 }), strings)).toBe(
      'Highlights, saved verses and notes',
    )
  })

  it('lists the other versions, and nothing without any', () => {
    const summary = aSummary({
      otherVersions: [
        { versionAbbreviation: 'NVI', count: 4 },
        { versionAbbreviation: 'ARA', count: 1 },
      ],
    })

    expect(otherVersionsText(summary, strings)).toBe('4 marks in NVI · 1 mark in ARA')
    expect(otherVersionsText(aSummary(), strings)).toBeNull()
  })
})

describe('account', () => {
  it('shows the signed in user, falling back to a generic name', () => {
    expect(accountTitle(aSignedInAccount(), strings)).toBe('Ana Souza')
    expect(accountSubtitle(aSignedInAccount(), strings)).toBe('ana@example.com')
    expect(accountTitle(aSignedInAccount({ displayName: '  ' }), strings)).toBe('User')
  })

  it('invites to sign in when logged out, and explains a failed sign in', () => {
    expect(accountTitle(anAccount(), strings)).toBe("You're not logged in")
    expect(accountSubtitle(anAccount(), strings)).toBe('Log in for a better experience.')
    expect(accountTitle(anAccount({ status: 'error' }), strings)).toBe('Error')
    expect(accountSubtitle(anAccount({ status: 'error' }), strings)).toBe('There was an error while logging in.')
  })

  it('takes up to two initials of the name', () => {
    expect(initials('ana maria souza')).toBe('AM')
    expect(initials('  Ana ')).toBe('A')
    expect(initials(null)).toBe('')
    expect(initials('😀 Ana')).toBe('😀A')
  })
})

describe('profileMessageText', () => {
  it('translates the snackbars by key, and ignores a key the web lacks', () => {
    expect(profileMessageText('no_progress_to_delete', strings)).toBe('No progress to delete')
    expect(profileMessageText('login_requires_internet', strings)).toBe('You need an internet connection to sign in')
    // Why: the web draws no check for updates, so it has no text for the check's answers.
    expect(profileMessageText('up_to_date', strings)).toBeNull()
    expect(profileMessageText('something_new', strings)).toBeNull()
  })
})
