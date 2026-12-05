import { act, fireEvent, render, screen, within } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import { ScreenIdContext, ScreenLabels, ScreenLabelsContext, ScreenPathContext } from '@/navigation/screenPath'
import { ScreenVisibilityContext } from '@/navigation/screenVisibility'
import { DayContent } from './DayContent'
import { aHero } from '@/features/study/testData'
import type { DayLoaded, DayStudyCard } from './model'
import { aDatePicker, aDay, aRow, aStudyCard, bookNames, fakeEvents } from './testData'

function renderContent(state: DayLoaded | null, events = fakeEvents(), card: DayStudyCard | null = aStudyCard()) {
  const content = (next: DayLoaded | null, nextCard: DayStudyCard | null) => (
    <DayContent state={next} studyCard={nextCard} bookNames={bookNames} events={events} />
  )
  const view = render(content(state, card))
  const rerender = (next: DayLoaded | null, nextCard: DayStudyCard | null = card) => {
    view.rerender(content(next, nextCard))
  }
  return { events, ...view, rerender }
}

/** The day over the Plans tab on the back stack, as the app draws it. */
function renderOverPlans(state: DayLoaded | null) {
  const events = fakeEvents()
  const labels = new ScreenLabels()
  labels.set('main', 'Plans')
  const popTo = vi.fn<(id: string) => void>()
  render(
    <ScreenLabelsContext value={labels}>
      <ScreenPathContext value={{ ids: ['main', 'day'], labels, popTo }}>
        <ScreenIdContext value="day">
          <DayContent state={state} studyCard={aStudyCard()} bookNames={bookNames} events={events} />
        </ScreenIdContext>
      </ScreenPathContext>
    </ScreenLabelsContext>,
  )
  return { events, labels, popTo }
}

function breadcrumb(): HTMLElement {
  return screen.getByRole('navigation', { name: 'You are here' })
}

/** The titles of the day's cards, in the order the page reads them. */
function cardOrder(): (string | null)[] {
  return ['Daily study', 'Passages', 'Planned Read Date', 'Notes'].sort(
    (first, second) =>
      screen.getByText(first).compareDocumentPosition(screen.getByText(second)) & Node.DOCUMENT_POSITION_FOLLOWING
        ? -1
        : 1,
  )
}

function notesField(): HTMLTextAreaElement {
  return screen.getByRole<HTMLTextAreaElement>('textbox', { name: 'Notes' })
}

describe('DayContent', () => {
  afterEach(() => {
    vi.unstubAllGlobals()
  })

  describe('loading', () => {
    it('shows a loading status with a way back before the day loads', () => {
      const { popTo } = renderOverPlans(null)

      expect(screen.getByRole('status').textContent).toBe('Loading')
      expect(screen.queryByRole('button', { name: 'Ask the AI' })).toBeNull()
      fireEvent.click(within(breadcrumb()).getByRole('button', { name: 'Plans' }))
      expect(popTo).toHaveBeenCalledWith('main')
    })
  })

  describe('header', () => {
    it('titles the day by its number in the plan, under its week', () => {
      renderContent(aDay())

      expect(screen.getByRole('heading', { level: 1 }).textContent).toBe('Day 12')
      expect(screen.getAllByText('Week 2')).toHaveLength(2)
    })

    it('says where the day is: the tab it came from, its week and itself', () => {
      renderOverPlans(aDay())

      const items = within(breadcrumb())
        .getAllByRole('listitem')
        .map((item) => item.textContent)
      expect(items).toEqual(['Plans', 'Week 2', 'Day 12'])
      expect(within(breadcrumb()).getByText('Day 12').getAttribute('aria-current')).toBe('page')
    })

    it('names itself for the screens above, and leaves the app its back event to go back through the ViewModel', () => {
      const { events, labels, popTo } = renderOverPlans(aDay())

      fireEvent.click(within(breadcrumb()).getByRole('button', { name: 'Plans' }))
      labels.back('day')?.()

      expect(popTo).toHaveBeenCalledWith('main')
      expect(events.handleBackClick).toHaveBeenCalledOnce()
      expect(labels.snapshot().get('day')).toBe('Day 12')
    })

    it('asks the AI through the ViewModel', () => {
      const { events } = renderContent(aDay())

      fireEvent.click(screen.getByRole('button', { name: 'Ask the AI' }))

      expect(events.handleAskAiClick).toHaveBeenCalledOnce()
    })
  })

  describe('layout', () => {
    it('leads with the study in one column on a tablet and a phone', () => {
      renderContent(aDay())

      expect(cardOrder()).toEqual(['Daily study', 'Passages', 'Planned Read Date', 'Notes'])
    })

    it('keeps what was typed in the notes when the window crosses from one layout to the other', () => {
      let isDesktop = false
      const listeners = new Set<() => void>()
      vi.stubGlobal('matchMedia', () => ({
        get matches() {
          return isDesktop
        },
        addEventListener: (_: string, listener: () => void) => listeners.add(listener),
        removeEventListener: (_: string, listener: () => void) => listeners.delete(listener),
      }))
      const { rerender } = renderContent(aDay())
      fireEvent.change(notesField(), { target: { value: 'a' } })
      fireEvent.change(notesField(), { target: { value: 'ab' } })

      act(() => {
        isDesktop = true
        for (const listener of listeners) listener()
      })
      rerender(aDay({ notes: 'a' }))

      expect(cardOrder()[0]).toBe('Passages')
      expect(notesField().value).toBe('ab')
    })

    it('reads the passages and the notes before the study and the dates on the desktop', () => {
      vi.stubGlobal('matchMedia', (query: string) => ({
        matches: query === '(min-width: 1024px)',
        addEventListener: () => undefined,
        removeEventListener: () => undefined,
      }))
      renderContent(aDay())

      expect(cardOrder()).toEqual(['Passages', 'Notes', 'Daily study', 'Planned Read Date'])
    })
  })

  describe('summary', () => {
    it('shows the week, the passages read and the planned date', () => {
      renderContent(aDay())

      expect(screen.getAllByText('Week 2')).not.toHaveLength(0)
      expect(screen.getByText('1 of 3 passages read')).toBeTruthy()
      expect(screen.getByText('Planned Read Date')).toBeTruthy()
      expect(screen.getByText('Jan 5, 2026')).toBeTruthy()
    })

    it('leaves out the planned date a day has none of', () => {
      renderContent(aDay({ plannedReadDate: null }))

      expect(screen.queryByText('Planned Read Date')).toBeNull()
    })
  })

  describe('passages', () => {
    it('lists a chapter, a partial chapter and a whole book with their read state', () => {
      renderContent(aDay())

      expect(screen.getByRole('checkbox', { name: 'Mark Genesis 1 as unread' }).getAttribute('aria-checked')).toBe(
        'true',
      )
      expect(screen.getByRole('checkbox', { name: 'Mark Genesis 2 as read' }).getAttribute('aria-checked')).toBe(
        'false',
      )
      expect(screen.getByText('Verses 1–17')).toBeTruthy()
      expect(screen.getByRole('checkbox', { name: 'Mark Obadiah as read' })).toBeTruthy()
    })

    it('falls back to the book id while the names are missing', () => {
      render(
        <DayContent
          state={aDay({ passageRows: [aRow()] })}
          studyCard={aStudyCard()}
          bookNames={new Map()}
          events={fakeEvents()}
        />,
      )

      expect(screen.getByRole('checkbox', { name: 'Mark GEN 1 as read' })).toBeTruthy()
    })

    it('toggles a passage by its row index', () => {
      const { events } = renderContent(aDay())

      fireEvent.click(screen.getByRole('checkbox', { name: 'Mark Obadiah as read' }))

      expect(events.handlePassageReadToggle).toHaveBeenCalledWith(2)
    })

    it('opens a passage in the reader by its row index, from a button that names it', () => {
      const { events } = renderContent(aDay())
      const open = screen.getByRole('button', { name: 'Read Genesis 2' })

      fireEvent.click(open)

      expect(events.handlePassageClick).toHaveBeenCalledWith(1)
      expect(open.textContent).toBe('Read')
    })

    it('tells each passage\'s read state to screen readers', () => {
      renderContent(aDay())

      const rows = screen.getAllByRole('listitem').filter((item) => item.textContent.includes('Genesis'))
      expect(rows.map((row) => row.textContent)).toEqual(['Genesis 1, ReadRead', 'Genesis 2Verses 1–17, UnreadRead'])
    })

    it('marks an unread day read, and a read day unread', () => {
      const { events, rerender } = renderContent(aDay())

      fireEvent.click(screen.getByRole('button', { name: 'Mark as Read' }))
      rerender(aDay({ isRead: true }))
      fireEvent.click(screen.getByRole('button', { name: 'Mark as Unread' }))

      expect(events.handleDayReadToggle).toHaveBeenCalledTimes(2)
    })
  })

  describe('daily study', () => {
    function studyCard(): HTMLElement {
      return screen.getByRole('group', { name: 'Daily study' })
    }

    it('says what generating costs, with the free analyses left, and sends its click to the card', () => {
      const { events } = renderContent(aDay())

      expect(within(studyCard()).getByText('2 free')).toBeTruthy()
      expect(within(studyCard()).getByText('Generating uses 1 free analysis')).toBeTruthy()
      const generate = within(studyCard()).getByRole('button', { name: 'Generate' })
      fireEvent.click(generate)

      expect(events.handleStudyCardClick).toHaveBeenCalledOnce()
      expect(document.getElementById(generate.getAttribute('aria-describedby') ?? '')?.textContent).toBe('Daily study')
    })

    it('offers to view a study that exists', () => {
      const generated = aStudyCard({ hero: aHero({ badge: 'generated', subtitle: 'view', button: 'view' }) })
      const { events } = renderContent(aDay(), fakeEvents(), generated)

      expect(within(studyCard()).getByText('Generated')).toBeTruthy()
      expect(within(studyCard()).getByText("Overview of this day's passages")).toBeTruthy()
      fireEvent.click(within(studyCard()).getByRole('button', { name: 'View' }))

      expect(events.handleStudyCardClick).toHaveBeenCalledOnce()
    })

    it('offers to unlock or to subscribe once the free analyses ran out, and marks a Pro reader', () => {
      const locked = aHero({ isLocked: true, badge: 'pro', subtitle: 'locked', button: 'unlock' })
      const { events, rerender } = renderContent(aDay(), fakeEvents(), aStudyCard({ hero: locked }))

      expect(within(studyCard()).getByText('PRO')).toBeTruthy()
      expect(studyCard().querySelector('svg.lucide-lock')).toBeTruthy()
      fireEvent.click(within(studyCard()).getByRole('button', { name: 'Unlock' }))
      rerender(aDay(), aStudyCard({ hero: { ...locked, button: 'subscribe' } }))
      fireEvent.click(within(studyCard()).getByRole('button', { name: 'Subscribe' }))

      expect(events.handleStudyCardClick).toHaveBeenCalledTimes(2)
    })

    it('shows the phase a study being written is in, and opens it to follow', () => {
      const { events } = renderContent(
        aDay(),
        fakeEvents(),
        aStudyCard({ isGenerating: true, currentPhaseIndex: 1 }),
      )

      expect(within(studyCard()).getByRole('status').textContent).toBe('Summarizing each chapter')
      expect(within(studyCard()).queryByText('2 free')).toBeNull()
      fireEvent.click(within(studyCard()).getByRole('button', { name: 'View' }))

      expect(events.handleStudyCardClick).toHaveBeenCalledOnce()
    })

    it('keeps the button busy while the study starts', () => {
      renderContent(aDay(), fakeEvents(), aStudyCard({ hero: aHero({ isStarting: true }) }))

      const button = within(studyCard()).getByRole<HTMLButtonElement>('button', { name: 'Generate' })
      expect(button.disabled).toBe(true)
      expect(button.getAttribute('aria-busy')).toBe('true')
    })

    it('draws a placeholder of its own while the card loads, apart from the day', () => {
      const { rerender } = renderContent(aDay(), fakeEvents(), null)

      expect(within(studyCard()).queryByRole('button')).toBeNull()
      expect(screen.getByRole('button', { name: 'Read Genesis 2' })).toBeTruthy()
      rerender(aDay(), aStudyCard({ hero: null }))
      expect(within(studyCard()).queryByRole('button')).toBeNull()
      rerender(aDay(), aStudyCard({ hero: aHero({ badge: 'loading' }) }))
      expect(within(studyCard()).getByRole('status', { name: 'Loading' })).toBeTruthy()
      expect(studyCard().querySelector('svg.lucide-lock')).toBeNull()
      expect(within(studyCard()).getByRole('button', { name: 'Generate' })).toBeTruthy()
      expect(within(studyCard()).queryByText('2 free')).toBeNull()
    })
  })

  describe('completed date', () => {
    it('shows only once the day is read', () => {
      renderContent(aDay())

      expect(screen.queryByText('Completed Date')).toBeNull()
      expect(screen.queryByRole('button', { name: 'Edit Completed Date' })).toBeNull()
    })

    it('shows the completed date and time, and opens the editor', () => {
      const { events } = renderContent(aDay({ isRead: true, readDate: '2026-01-05T07:05' }))

      expect(screen.getByText('Completed Date')).toBeTruthy()
      expect(screen.getByText(/Jan 5, 2026, 7:05/)).toBeTruthy()
      fireEvent.click(screen.getByRole('button', { name: 'Edit Completed Date' }))

      expect(events.handleEditDateClick).toHaveBeenCalledOnce()
    })

    it('says when a read day has no date', () => {
      renderContent(aDay({ isRead: true, readDate: null }))

      expect(screen.getByText('No date set')).toBeTruthy()
    })

    it('edits the date and time in one form while the ViewModel shows its picker', () => {
      const { events } = renderContent(aDay({ isRead: true, datePicker: aDatePicker({ visiblePicker: 'date' }) }))
      const dialog = screen.getByRole('dialog', { name: 'Edit Completed Date' })
      const date = within(dialog).getByLabelText<HTMLInputElement>('Completed Date')
      const time = within(dialog).getByLabelText<HTMLInputElement>('Select Time')

      expect(date.value).toBe('2026-01-05')
      expect(date.max).toBe('2026-01-10')
      expect(time.value).toBe('07:05')
      fireEvent.change(date, { target: { value: '2026-01-08' } })
      fireEvent.change(time, { target: { value: '21:30' } })
      fireEvent.click(within(dialog).getByRole('button', { name: 'Done' }))

      expect(events.handleEditReadDate).toHaveBeenCalledWith('2026-01-08', 21, 30)
    })

    it('refuses a day after the latest selectable one', () => {
      const { events } = renderContent(aDay({ isRead: true, datePicker: aDatePicker({ visiblePicker: 'time' }) }))
      const dialog = screen.getByRole('dialog')

      fireEvent.change(within(dialog).getByLabelText('Completed Date'), { target: { value: '2026-01-11' } })
      const done = within(dialog).getByRole<HTMLButtonElement>('button', { name: 'Done' })
      fireEvent.click(done)

      expect(done.disabled).toBe(true)
      expect(within(dialog).getByLabelText('Completed Date').getAttribute('aria-invalid')).toBe('true')
      expect(events.handleEditReadDate).not.toHaveBeenCalled()
    })

    it('dismisses the picker instead of showing it over a screen that covers the day', () => {
      const events = fakeEvents()
      render(
        <ScreenVisibilityContext value={false}>
          <DayContent
            state={aDay({ isRead: true, datePicker: aDatePicker({ visiblePicker: 'date' }) })}
            studyCard={aStudyCard()}
            bookNames={bookNames}
            events={events}
          />
        </ScreenVisibilityContext>,
      )

      expect(screen.queryByRole('dialog')).toBeNull()
      expect(events.handleDismissPicker).toHaveBeenCalledOnce()
    })

    it('dismisses the picker from Cancel and from Escape', () => {
      const { events } = renderContent(aDay({ isRead: true, datePicker: aDatePicker({ visiblePicker: 'date' }) }))

      fireEvent.click(screen.getByRole('button', { name: 'Cancel' }))
      fireEvent.keyDown(screen.getByRole('dialog'), { key: 'Escape' })

      expect(events.handleDismissPicker).toHaveBeenCalledTimes(2)
      expect(events.handleEditReadDate).not.toHaveBeenCalled()
    })
  })

  describe('notes', () => {
    it('shows the stored notes and reports the focus', () => {
      const { events } = renderContent(aDay({ notes: 'Abraham' }))

      fireEvent.focus(notesField())

      expect(notesField().value).toBe('Abraham')
      expect(notesField().placeholder).toBe("Write your personal notes about the day's passages…")
      expect(events.handleNotesFocus).toHaveBeenCalledOnce()
    })

    it('sends each change to the ViewModel', () => {
      const { events } = renderContent(aDay())

      fireEvent.change(notesField(), { target: { value: 'In the beginning' } })

      expect(events.handleNotesChange).toHaveBeenCalledWith('In the beginning')
      expect(notesField().value).toBe('In the beginning')
    })

    it('keeps newer typing when an older state arrives late', () => {
      const { rerender } = renderContent(aDay())

      fireEvent.change(notesField(), { target: { value: 'a' } })
      fireEvent.change(notesField(), { target: { value: 'ab' } })
      rerender(aDay({ notes: 'a' }))

      expect(notesField().value).toBe('ab')
    })

    it('takes notes the ViewModel changed by itself, such as deleted ones', () => {
      const { rerender } = renderContent(aDay({ notes: 'Old' }))

      fireEvent.change(notesField(), { target: { value: 'Older' } })
      rerender(aDay({ notes: 'Older' }))
      rerender(aDay({ notes: '' }))

      expect(notesField().value).toBe('')
    })

    it('clears the notes through the ViewModel', () => {
      const { events } = renderContent(aDay({ notes: 'Abraham' }))

      fireEvent.click(screen.getByRole('button', { name: 'Clear Notes' }))

      expect(events.handleNotesClear).toHaveBeenCalledOnce()
    })
  })

  it('shows its strings in the provider locale', () => {
    render(
      <I18nProvider locale="es">
        <DayContent
          state={aDay()}
          studyCard={aStudyCard()}
          bookNames={bookNames}
          events={fakeEvents()}
        />
      </I18nProvider>,
    )

    expect(screen.getByRole('heading', { level: 1 }).textContent).toBe('Día 12')
    expect(screen.getByText('1 de 3 pasajes leídos')).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Marcar como leído' })).toBeTruthy()
  })
})
