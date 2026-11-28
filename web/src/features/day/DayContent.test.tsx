import { fireEvent, render, screen, within } from '@testing-library/react'
import { describe, expect, it } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import { ScreenVisibilityContext } from '@/navigation/screenVisibility'
import { DayContent } from './DayContent'
import type { DayLoaded } from './model'
import { aDatePicker, aDay, aRow, bookNames, fakeEvents } from './testData'

function renderContent(state: DayLoaded | null, events = fakeEvents()) {
  const view = render(<DayContent state={state} bookNames={bookNames} events={events} />)
  const rerender = (next: DayLoaded | null) => {
    view.rerender(<DayContent state={next} bookNames={bookNames} events={events} />)
  }
  return { events, ...view, rerender }
}

function notesField(): HTMLTextAreaElement {
  return screen.getByRole<HTMLTextAreaElement>('textbox', { name: 'Notes' })
}

describe('DayContent', () => {
  describe('loading', () => {
    it('shows a loading status with a way back before the day loads', () => {
      const { events } = renderContent(null)

      expect(screen.getByRole('status').textContent).toBe('Loading')
      expect(screen.queryByRole('button', { name: 'Ask the AI' })).toBeNull()
      fireEvent.click(screen.getByRole('button', { name: 'Back' }))
      expect(events.handleBackClick).toHaveBeenCalledOnce()
    })
  })

  describe('header', () => {
    it('titles the day by its number in the plan', () => {
      renderContent(aDay())

      expect(screen.getByRole('heading', { level: 1 }).textContent).toBe('Day 12')
    })

    it('goes back and asks the AI through the ViewModel', () => {
      const { events } = renderContent(aDay())

      fireEvent.click(screen.getByRole('button', { name: 'Back' }))
      fireEvent.click(screen.getByRole('button', { name: 'Ask the AI' }))

      expect(events.handleBackClick).toHaveBeenCalledOnce()
      expect(events.handleAskAiClick).toHaveBeenCalledOnce()
    })
  })

  describe('summary', () => {
    it('shows the week, the passages read and the planned date', () => {
      renderContent(aDay())

      expect(screen.getByText('Week 2')).toBeTruthy()
      expect(screen.getByText('1 of 3 passages read')).toBeTruthy()
      expect(screen.getByRole('progressbar', { name: '1 of 3 passages read' })).toBeTruthy()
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
      render(<DayContent state={aDay({ passageRows: [aRow()] })} bookNames={new Map()} events={fakeEvents()} />)

      expect(screen.getByRole('checkbox', { name: 'Mark GEN 1 as read' })).toBeTruthy()
    })

    it('toggles a passage by its row index', () => {
      const { events } = renderContent(aDay())

      fireEvent.click(screen.getByRole('checkbox', { name: 'Mark Obadiah as read' }))

      expect(events.handlePassageReadToggle).toHaveBeenCalledWith(2)
    })

    it('opens a passage by its row index, telling its read state and what it does', () => {
      const { events } = renderContent(aDay())
      const open = screen.getByRole('button', { name: /^Genesis 2/ })

      fireEvent.click(open)

      expect(events.handlePassageClick).toHaveBeenCalledWith(1)
      expect(open.textContent).toContain('Unread')
      expect(document.getElementById(open.getAttribute('aria-describedby') ?? '')?.textContent).toBe(
        'Opens the chapter',
      )
    })

    it('marks an unread day read, and a read day unread', () => {
      const { events, rerender } = renderContent(aDay())

      fireEvent.click(screen.getByRole('button', { name: 'Mark as Read' }))
      rerender(aDay({ isRead: true }))
      fireEvent.click(screen.getByRole('button', { name: 'Mark as Unread' }))

      expect(events.handleDayReadToggle).toHaveBeenCalledTimes(2)
    })
  })

  it('opens the daily study', () => {
    const { events } = renderContent(aDay())

    fireEvent.click(screen.getByRole('button', { name: /Daily study/ }))

    expect(events.handleDayStudyClick).toHaveBeenCalledOnce()
  })

  describe('completed date', () => {
    it('shows only once the day is read', () => {
      renderContent(aDay())

      expect(screen.queryByRole('heading', { name: 'Completed Date' })).toBeNull()
    })

    it('shows the completed date and time, and opens the editor', () => {
      const { events } = renderContent(aDay({ isRead: true, readDate: '2026-01-05T07:05' }))

      expect(screen.getByRole('heading', { name: 'Completed Date' })).toBeTruthy()
      fireEvent.click(screen.getByRole('button', { name: /Jan 5, 2026, 7:05/ }))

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
        <DayContent state={aDay()} bookNames={bookNames} events={fakeEvents()} />
      </I18nProvider>,
    )

    expect(screen.getByRole('heading', { level: 1 }).textContent).toBe('Día 12')
    expect(screen.getByText('1 de 3 pasajes leídos')).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Marcar como leído' })).toBeTruthy()
  })
})
