import type { StudyHints, StudyMessages } from '@/i18n/messages'
import { labelOf } from '@/lib/format'
import type { StudyHero, StudyMessage } from './model'

/**
 * A study badge in words, from the key the presenters give: "PRO", "Generated", or the free analyses left ("3 free").
 * Null for no badge, and for a key this app doesn't know yet.
 */
export function studyBadgeLabel(kind: string | null | undefined, freeLeft: number, strings: StudyMessages): string | null {
  switch (kind) {
    case 'pro':
      return strings.proBadge
    case 'generated':
      return strings.generated
    case 'free':
      return strings.quotaFree(freeLeft)
    default:
      return null
  }
}

/** The hero's badge text, null for none and while the quota loads (the hero draws a placeholder then). */
export function heroBadgeText(hero: StudyHero, strings: StudyMessages): string | null {
  return studyBadgeLabel(hero.badge, hero.freeLeft, strings)
}

/** Whether the hero's badge is the accent one (Pro or generated) rather than the free quota's. */
export function isAccentBadge(hero: StudyHero): boolean {
  return hero.badge === 'pro' || hero.badge === 'generated'
}

/** The line under the hero's title, in the screen's own words except for the shared locked one. */
export function heroSubtitle(hero: StudyHero, hints: StudyHints, strings: StudyMessages): string {
  if (hero.subtitle === 'locked') return strings.exhaustedSubtitle(hero.freeLimit)
  return labelOf(hints, hero.subtitle)
}

/** The hero button's label. */
export function heroButtonLabel(hero: StudyHero, strings: StudyMessages): string {
  return labelOf(strings.buttons, hero.button)
}

/** A notice's text; null for a key this app doesn't know yet. */
export function studyMessageText(message: StudyMessage, strings: StudyMessages): string | null {
  if (message.key === 'limit_reached') return strings.limitReached
  if (message.key === 'offline') return strings.offline
  if (message.key === 'wait_for_generations') return strings.waitForGenerations(message.count)
  return null
}
