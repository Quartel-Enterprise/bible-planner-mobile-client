import type { DayReadingCompleteMessages, Locale } from '@/i18n/messages'
import { formatPlanDate } from '@/lib/format'
import type { DayReadingCompleteState, StudyCta } from './model'

/** The planned day, such as "March 3", or null for today's reading, which every text calls today. */
export function dayLabel(state: DayReadingCompleteState, locale: Locale): string | null {
  if (state.timing === 'on_time') return null
  return formatPlanDate(state.plannedReadDate, locale, { month: 'long', day: 'numeric' })
}

/** The sheet's texts, by the day's timing, as the other UIs word them. */
export function headlineTexts(
  state: DayReadingCompleteState,
  readingLabel: string,
  day: string | null,
  locale: Locale,
  strings: DayReadingCompleteMessages,
) {
  if (day === null) {
    return {
      kicker: strings.kickerToday,
      title: strings.titleOnTime(readingLabel),
      body: strings.bodyOnTime(state.chapterCount),
      cardTitle: strings.cardTitleToday,
    }
  }
  const isOverdue = state.timing === 'overdue'
  return {
    kicker: strings.kickerOtherDay(day.toLocaleUpperCase(locale)),
    title: isOverdue ? strings.titleOverdue(day) : strings.titleEarly(day),
    body: isOverdue ? strings.bodyOverdue(state.chapterCount, day) : strings.bodyEarly(state.chapterCount, day),
    cardTitle: strings.cardTitleOtherDay(day),
  }
}

/** The study button's title: unlock or subscribe once the free analyses are used up, generate or view otherwise. */
export function ctaTitle(cta: StudyCta, isToday: boolean, strings: DayReadingCompleteMessages): string {
  if (cta.kind === 'free_exhausted') return cta.isRewardedUnlockOffered ? strings.ctaUnlock : strings.ctaSubscribe
  if (cta.kind === 'free_with_quota') return isToday ? strings.ctaGenerateToday : strings.ctaGenerateOtherDay
  return isToday ? strings.ctaViewToday : strings.ctaViewOtherDay
}

/** The free analyses left, or that they are used up; null for Pro. */
export function quotaHint(cta: StudyCta, strings: DayReadingCompleteMessages): string | null {
  if (cta.kind === 'free_with_quota') return strings.quotaHint(cta.remaining, cta.limit)
  if (cta.kind === 'free_exhausted') return strings.quotaExhausted(cta.limit)
  return null
}

/** The text of a message key DayReadingCompletePresenter gives, or null for one this app doesn't know yet. */
export function messageText(key: string, strings: DayReadingCompleteMessages): string | null {
  return key === 'offline' || key === 'never_show_confirmation' ? strings.messages[key] : null
}
