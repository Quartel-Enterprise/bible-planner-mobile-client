import { describe, expect, it } from 'vitest'

import { messages } from '@/i18n/messages'
import { heroBadgeText, heroButtonLabel, heroSubtitle, isAccentBadge, studyMessageText } from './format'
import { aHero } from './testData'

const strings = messages.en.study

describe('study hero', () => {
  it('words each badge, none while the quota loads', () => {
    expect(heroBadgeText(aHero({ badge: 'free', freeLeft: 2 }), strings)).toBe('2 free')
    expect(heroBadgeText(aHero({ badge: 'pro' }), strings)).toBe('PRO')
    expect(heroBadgeText(aHero({ badge: 'generated' }), strings)).toBe('Generated')
    expect(heroBadgeText(aHero({ badge: 'loading' }), strings)).toBeNull()
    expect(heroBadgeText(aHero({ badge: null }), strings)).toBeNull()
  })

  it('accents the Pro and generated badges only', () => {
    expect(isAccentBadge(aHero({ badge: 'pro' }))).toBe(true)
    expect(isAccentBadge(aHero({ badge: 'generated' }))).toBe(true)
    expect(isAccentBadge(aHero({ badge: 'free' }))).toBe(false)
  })

  it("takes the screen's hint, and the shared one once the free analyses ran out", () => {
    expect(heroSubtitle(aHero({ subtitle: 'generate_pro' }), strings.dayHints, strings)).toBe(
      "Generate an overview of this day's passages",
    )
    expect(heroSubtitle(aHero({ subtitle: 'locked', freeLimit: 3 }), strings.chapterHints, strings)).toBe(
      'You have used your 3 free analyses',
    )
  })

  it('labels the button by its key', () => {
    expect(heroButtonLabel(aHero({ button: 'unlock' }), strings)).toBe('Unlock')
    expect(heroButtonLabel(aHero({ button: 'subscribe' }), strings)).toBe('Subscribe')
  })
})

describe('studyMessageText', () => {
  it('words the limit and the generations to wait for', () => {
    expect(studyMessageText({ key: 'limit_reached', count: 0 }, strings)).toBe("You've used all your free analyses.")
    expect(studyMessageText({ key: 'offline', count: 0 }, strings)).toBe(
      "You're offline right now, so the study can't be generated.",
    )
    expect(studyMessageText({ key: 'wait_for_generations', count: 1 }, strings)).toBe(
      'Wait for the current analysis to finish before generating a new one.',
    )
    expect(studyMessageText({ key: 'wait_for_generations', count: 2 }, strings)).toBe(
      'Wait for the 2 ongoing analyses to finish before generating a new one.',
    )
  })

  it('shows nothing for a key it does not know', () => {
    expect(studyMessageText({ key: 'later', count: 0 }, strings)).toBeNull()
  })
})
