import type { StudyHero } from './model'

/** A hero that generates for free, with two free analyses left; override what a test needs. */
export function aHero(overrides: Partial<StudyHero> = {}): StudyHero {
  return {
    isLocked: false,
    badge: 'free',
    freeLeft: 2,
    subtitle: 'generate',
    freeLimit: 3,
    button: 'generate',
    isStarting: false,
    ...overrides,
  }
}
