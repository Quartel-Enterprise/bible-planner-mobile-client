import { act, fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import { FLASH_DURATION_MS, ReadingPlanContent } from './ReadingPlanContent'
import { weekElementId } from './format'
import type { ReadingPlanState } from './model'
import {
  aDay,
  aDayRef,
  aLoaded,
  aSection,
  aState,
  aStatus,
  aWeek,
  bookNames,
  fakeEvents,
} from './testData'

function renderContent(state: ReadingPlanState | null, events = fakeEvents()) {
  const view = render(<ReadingPlanContent state={state} bookNames={bookNames} events={events} />)
  return { events, ...view }
}

describe('ReadingPlanContent', () => {
  afterEach(() => {
    vi.useRealTimers()
  })

  describe('loading', () => {
    it('shows a loading status before the first state', () => {
      renderContent(null)

      expect(screen.getByRole('status').textContent).toBe('Loading')
      expect(screen.queryByRole('radio')).toBeNull()
    })

    it('shows the plan order while the plan loads', () => {
      renderContent(aState({ loaded: null }))

      expect(screen.getByRole('status')).toBeTruthy()
      expect(screen.getByRole('radio', { name: 'Chronological Order' }).getAttribute('aria-checked')).toBe('true')
      expect(screen.queryByRole('checkbox')).toBeNull()
    })
  })

  describe('plan order', () => {
    it('marks the selected plan', () => {
      renderContent(aState({ plan: 'books' }))

      expect(screen.getByRole('radiogroup', { name: 'Reading order' })).toBeTruthy()
      expect(screen.getByRole('radio', { name: 'Book Order' }).getAttribute('aria-checked')).toBe('true')
      expect(screen.getByRole('radio', { name: 'Chronological Order' }).getAttribute('aria-checked')).toBe('false')
    })

    it('switches to the other plan', () => {
      const { events } = renderContent(aState())

      fireEvent.click(screen.getByRole('radio', { name: 'Book Order' }))

      expect(events.handlePlanClick).toHaveBeenCalledWith('books')
    })

    it('does not send an event for the plan already selected', () => {
      const { events } = renderContent(aState())

      fireEvent.click(screen.getByRole('radio', { name: 'Chronological Order' }))

      expect(events.handlePlanClick).not.toHaveBeenCalled()
    })

    it('moves focus between the plans with the arrow keys', async () => {
      renderContent(aState())
      const chronological = screen.getByRole('radio', { name: 'Chronological Order' })
      act(() => {
        chronological.focus()
      })

      fireEvent.keyDown(chronological, { key: 'ArrowRight' })

      await waitFor(() => {
        expect(document.activeElement).toBe(screen.getByRole('radio', { name: 'Book Order' }))
      })
    })
  })

  describe('hero', () => {
    it("shows today's reading with its book names and day", () => {
      renderContent(aState())

      expect(screen.getByText("Today's reading")).toBeTruthy()
      expect(screen.getByRole('heading', { name: 'Genesis 1-3' })).toBeTruthy()
      expect(screen.getByText('Day 1 of 365')).toBeTruthy()
      expect(screen.getByText('Jan 5')).toBeTruthy()
    })

    it('marks the next day read', () => {
      const { events } = renderContent(
        aState({ loaded: aLoaded({ status: aStatus({ nextDay: aDayRef({ weekNumber: 3, dayNumber: 2 }) }) }) }),
      )

      fireEvent.click(screen.getByRole('button', { name: 'Mark as read' }))

      expect(events.handleDayReadClick).toHaveBeenCalledWith(3, 2)
    })

    it('opens the day from its only filled button, named after where the reader is in the plan', () => {
      const day = aDayRef({ weekNumber: 3, dayNumber: 2 })
      const labels: [mode: string, label: string][] = [
        ['on_track', 'Read now'],
        ['new', 'Start reading'],
        ['caught_up', 'Read ahead'],
        ['ahead', 'Continue reading'],
      ]
      for (const [mode, label] of labels) {
        const { events, unmount } = renderContent(aState({ loaded: aLoaded({ status: aStatus({ mode, nextDay: day }) }) }))

        fireEvent.click(screen.getByRole('button', { name: label }))

        expect(events.handleDayClick).toHaveBeenCalledWith(3, 2)
        expect(events.handleResumeReadingClick).not.toHaveBeenCalled()
        unmount()
      }
    })

    it('resumes a plan that is behind in the reader', () => {
      const { events } = renderContent(
        aState({
          loaded: aLoaded({ status: aStatus({ mode: 'behind', nextDay: aDayRef({ weekNumber: 3, dayNumber: 2 }) }) }),
        }),
      )

      fireEvent.click(screen.getByRole('button', { name: 'Resume reading' }))

      expect(events.handleResumeReadingClick).toHaveBeenCalledWith(3, 2)
      expect(events.handleDayClick).not.toHaveBeenCalled()
    })

    it('shows how far ahead the reader is without a date', () => {
      renderContent(
        aState({
          loaded: aLoaded({ status: aStatus({ mode: 'ahead', daysAhead: 1, nextDay: aDayRef({ globalIndex: 9 }) }) }),
        }),
      )

      expect(screen.getByText("You're ahead")).toBeTruthy()
      expect(screen.getByText('Next · Day 9')).toBeTruthy()
      expect(screen.getByText("You're 1 day ahead of plan. Keep your pace.")).toBeTruthy()
      expect(screen.queryByText('Jan 5')).toBeNull()
    })

    it('reassures a reader behind and skips to today', () => {
      const { events } = renderContent(
        aState({
          loaded: aLoaded({
            status: aStatus({
              mode: 'behind',
              daysBehind: 3,
              todayDay: aDayRef({ globalIndex: 4, passages: [{ bookId: 'EXO', chapterRanges: '1' }] }),
            }),
          }),
        }),
      )

      expect(screen.getByText('Pick up where you left off', { selector: 'p' })).toBeTruthy()
      expect(screen.getByText('Day 1 · Jan 5')).toBeTruthy()
      expect(screen.getByText("You're 3 days behind — no rush.")).toBeTruthy()

      fireEvent.click(screen.getByRole('button', { name: 'Skip to today · Day 4 (Exodus 1)' }))

      expect(events.handleSkipToTodayClick).toHaveBeenCalledOnce()
    })

    it('leaves the date out of a day behind that has none', () => {
      renderContent(
        aState({
          loaded: aLoaded({
            status: aStatus({ mode: 'behind', nextDay: aDayRef({ globalIndex: 6, plannedReadDate: null }) }),
          }),
        }),
      )

      expect(screen.getByText('Day 6', { selector: 'p' })).toBeTruthy()
      expect(screen.queryByText(/Day 6 ·/)).toBeNull()
    })

    it('celebrates a finished plan', () => {
      renderContent(aState({ loaded: aLoaded({ status: aStatus({ mode: 'done', nextDay: null, totalDays: 365 }) }) }))

      expect(screen.getByRole('heading', { name: 'Plan complete!' })).toBeTruthy()
      expect(screen.getByText('What an achievement. 365 days in the Word.')).toBeTruthy()
      expect(screen.queryByRole('button', { name: 'Mark as read' })).toBeNull()
      expect(screen.queryByRole('button', { name: 'Read now' })).toBeNull()
    })
  })

  describe('progress', () => {
    it('shows the share read, the days and the motivation', () => {
      renderContent(aState())
      const progress = screen.getByRole('region', { name: 'Plan progress' })

      expect(within(progress).getByText('12.5%')).toBeTruthy()
      expect(within(progress).getByText('10 of 365 days')).toBeTruthy()
      expect(within(progress).getByText('355 days remaining')).toBeTruthy()
      expect(within(progress).getByText('Great start! The habit is forming.')).toBeTruthy()
    })

    it('shows the streak', () => {
      renderContent(aState({ loaded: aLoaded({ status: aStatus({ shownStreakDays: 1 }) }) }))

      expect(screen.getByText('1 day in a row')).toBeTruthy()
    })

    it('shows how long a reader behind has not read instead of the streak', () => {
      renderContent(
        aState({ loaded: aLoaded({ status: aStatus({ mode: 'behind', shownStreakDays: 4, daysSinceLastRead: 2 }) }) }),
      )

      expect(screen.getByText('No reading for 2 days')).toBeTruthy()
      expect(screen.queryByText('4 days in a row')).toBeNull()
    })

    it('names the book of a milestone', () => {
      renderContent(aState({ loaded: aLoaded({ motivation: { key: 'milestone_book_completed', bookId: 'RUT' } }) }))

      expect(screen.getByText('You finished Ruth. Next chapter!')).toBeTruthy()
    })
  })

  describe('weeks', () => {
    it('titles each group, and the current one for a reader behind', () => {
      renderContent(
        aState({
          loaded: aLoaded({
            status: aStatus({ mode: 'behind' }),
            sections: [
              aSection({ group: 'current', weeks: [aWeek({ number: 2 })] }),
              aSection({ group: 'upcoming', weeks: [aWeek({ number: 3 })] }),
              aSection({ group: 'completed', weeks: [aWeek({ number: 1 })] }),
            ],
          }),
        }),
      )

      const titles = screen.getAllByRole('heading', { level: 2 }).map((heading) => heading.textContent)
      expect(titles).toEqual(
        expect.arrayContaining(['Pick up where you left off', 'Up next', 'Completed']),
      )
    })

    it('expands and collapses a week', () => {
      const { events } = renderContent(
        aState({ loaded: aLoaded({ sections: [aSection({ weeks: [aWeek({ number: 7, isExpanded: false })] })] }) }),
      )
      const trigger = screen.getByRole('button', { name: /Week 7/ })

      expect(trigger.getAttribute('aria-expanded')).toBe('false')
      expect(screen.queryByRole('checkbox')).toBeNull()

      fireEvent.click(trigger)

      expect(events.handleWeekExpandClick).toHaveBeenCalledWith(7)
    })

    it('summarizes a week', () => {
      renderContent(aState({ loaded: aLoaded({ sections: [aSection({ weeks: [aWeek({ readDaysCount: 2, totalDays: 7 })] })] }) }))

      expect(screen.getByRole('button', { name: /Week 1/ }).textContent).toContain('2 of 7 days')
    })

    it('shows each day with its read state, date and passages', () => {
      renderContent(
        aState({
          loaded: aLoaded({
            sections: [
              aSection({
                weeks: [
                  aWeek({
                    days: [aDay({ number: 1, globalIndex: 8, isRead: true }), aDay({ number: 2, globalIndex: 9 })],
                  }),
                ],
              }),
            ],
          }),
        }),
      )

      expect(screen.getByRole('checkbox', { name: 'Day 8 read' }).getAttribute('aria-checked')).toBe('true')
      expect(screen.getByRole('checkbox', { name: 'Day 9 read' }).getAttribute('aria-checked')).toBe('false')
      expect(screen.getAllByText('January 5, 2026')).toHaveLength(2)
      expect(screen.getAllByText('Genesis 1-3', { selector: 'span' })).toHaveLength(2)
    })

    it('toggles a day read', () => {
      const { events } = renderContent(
        aState({
          loaded: aLoaded({
            sections: [aSection({ weeks: [aWeek({ number: 4, days: [aDay({ number: 3, globalIndex: 24 })] })] })],
          }),
        }),
      )

      fireEvent.click(screen.getByRole('checkbox', { name: 'Day 24 read' }))

      expect(events.handleDayReadClick).toHaveBeenCalledWith(4, 3)
    })

    it('opens a day from its date and passages, without toggling it', () => {
      const { events } = renderContent(
        aState({
          loaded: aLoaded({
            sections: [aSection({ weeks: [aWeek({ number: 4, days: [aDay({ number: 3, globalIndex: 24 })] })] })],
          }),
        }),
      )

      fireEvent.click(screen.getByRole('button', { name: /Day 24/ }))

      expect(events.handleDayClick).toHaveBeenCalledWith(4, 3)
      expect(events.handleDayReadClick).not.toHaveBeenCalled()
    })

    it('badges today and an overdue day', () => {
      renderContent(
        aState({
          loaded: aLoaded({
            sections: [
              aSection({
                weeks: [
                  aWeek({
                    days: [
                      aDay({ globalIndex: 1, isOverdue: true }),
                      aDay({ globalIndex: 2, isToday: true }),
                      aDay({ globalIndex: 3, isToday: true, isRead: true }),
                    ],
                  }),
                ],
              }),
            ],
          }),
        }),
      )

      expect(screen.getAllByText('Overdue')).toHaveLength(1)
      expect(screen.getAllByText('Today')).toHaveLength(1)
    })

    it('offers the weeks a collapsed group hides', () => {
      const { events } = renderContent(
        aState({
          loaded: aLoaded({
            sections: [
              aSection({ group: 'upcoming', weeks: [aWeek({ number: 2 }), aWeek({ number: 3 })], totalWeeks: 5, isExpanded: false }),
            ],
          }),
        }),
      )
      const showMore = screen.getByRole('button', { name: 'See 3 more weeks' })

      expect(showMore.getAttribute('aria-expanded')).toBe('false')
      fireEvent.click(showMore)

      expect(events.handleToggleUpcomingExpanded).toHaveBeenCalledOnce()
      expect(events.handleToggleCompletedExpanded).not.toHaveBeenCalled()
    })

    it('collapses an expanded completed group', () => {
      const { events } = renderContent(
        aState({
          loaded: aLoaded({
            sections: [aSection({ group: 'completed', weeks: [aWeek({ number: 1 })], totalWeeks: 3, isExpanded: true })],
          }),
        }),
      )

      fireEvent.click(screen.getByRole('button', { name: 'See less' }))

      expect(events.handleToggleCompletedExpanded).toHaveBeenCalledOnce()
    })

    it('has no show more button when the group shows every week', () => {
      renderContent(aState())

      expect(screen.queryByRole('button', { name: /See/ })).toBeNull()
    })
  })

  describe('scrolling and flashing', () => {
    it('scrolls to the week the ViewModel asks for, then says it is done', () => {
      const scrollIntoView = vi.spyOn(Element.prototype, 'scrollIntoView')
      const { events } = renderContent(
        aState({
          scrollToWeekNumber: 5,
          loaded: aLoaded({ sections: [aSection({ weeks: [aWeek({ number: 5 })] })] }),
        }),
      )

      expect(scrollIntoView).toHaveBeenCalledOnce()
      expect(scrollIntoView.mock.contexts[0]).toBe(document.getElementById(weekElementId(5)))
      expect(events.handleScrollToWeekCompleted).toHaveBeenCalledOnce()
      scrollIntoView.mockRestore()
    })

    it("keeps today's reading in view on the first load's automatic scroll", () => {
      const scrollIntoView = vi.spyOn(Element.prototype, 'scrollIntoView')
      const { events } = renderContent(
        aState({
          scrollToWeekNumber: 5,
          scrollToWeekIsAutomatic: true,
          loaded: aLoaded({ sections: [aSection({ weeks: [aWeek({ number: 5 })] })] }),
        }),
      )

      expect(scrollIntoView).not.toHaveBeenCalled()
      expect(events.handleScrollToWeekCompleted).toHaveBeenCalledOnce()
      scrollIntoView.mockRestore()
    })

    it('waits for the plan before handling a scroll', () => {
      const { events } = renderContent(aState({ scrollToWeekNumber: 5, loaded: null }))

      expect(events.handleScrollToWeekCompleted).not.toHaveBeenCalled()
    })

    it('focuses the flashed day and ends the flash', () => {
      vi.useFakeTimers()
      const { events } = renderContent(
        aState({
          loaded: aLoaded({
            flashTargetGlobalIndex: 9,
            sections: [aSection({ weeks: [aWeek({ days: [aDay({ globalIndex: 8 }), aDay({ number: 2, globalIndex: 9 })] })] })],
          }),
        }),
      )

      expect(document.activeElement).toBe(screen.getByRole('checkbox', { name: 'Day 9 read' }))
      expect(events.handleFlashCompleted).not.toHaveBeenCalled()

      act(() => {
        vi.advanceTimersByTime(FLASH_DURATION_MS)
      })

      expect(events.handleFlashCompleted).toHaveBeenCalledOnce()
    })

    it('ends the flash when the flashed day leaves the screen before it ends', () => {
      vi.useFakeTimers()
      const events = fakeEvents()
      const flashing = (isExpanded: boolean) =>
        aState({
          loaded: aLoaded({
            flashTargetGlobalIndex: 9,
            sections: [aSection({ weeks: [aWeek({ isExpanded, days: [aDay({ globalIndex: 9 })] })] })],
          }),
        })
      const { rerender } = renderContent(flashing(true), events)

      rerender(<ReadingPlanContent state={flashing(false)} bookNames={bookNames} events={events} />)
      expect(screen.queryByRole('checkbox')).toBeNull()
      act(() => {
        vi.advanceTimersByTime(FLASH_DURATION_MS)
      })

      expect(events.handleFlashCompleted).toHaveBeenCalledOnce()
    })

    it('does not time a flash while nothing flashes', () => {
      vi.useFakeTimers()
      const { events } = renderContent(aState())

      act(() => {
        vi.advanceTimersByTime(FLASH_DURATION_MS * 2)
      })

      expect(events.handleFlashCompleted).not.toHaveBeenCalled()
    })
  })

  it('draws the screen in the provider locale', () => {
    render(
      <I18nProvider locale="pt-BR">
        <ReadingPlanContent state={aState()} bookNames={bookNames} events={fakeEvents()} />
      </I18nProvider>,
    )

    expect(screen.getByRole('radio', { name: 'Ordem Cronológica' })).toBeTruthy()
    expect(screen.getByText('Leitura de hoje')).toBeTruthy()
    expect(screen.getByRole('checkbox', { name: 'Dia 1 lido' })).toBeTruthy()
    expect(screen.getByText('5 de janeiro de 2026')).toBeTruthy()
  })
})
