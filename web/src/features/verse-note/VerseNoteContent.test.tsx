import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import { ScreenVisibilityContext } from '@/navigation/screenVisibility'
import { VerseNoteContent } from './VerseNoteContent'
import type { VerseNoteEvents, VerseNoteState } from './model'

const bookNames: ReadonlyMap<string, string> = new Map([['JHN', 'John']])

function aNote(overrides: Partial<VerseNoteState> = {}): VerseNoteState {
  return {
    bookId: 'JHN',
    chapterNumber: 3,
    verseNumbers: '16-17',
    quote: 'For God so loved the world',
    text: '',
    isSaveEnabled: false,
    isExisting: false,
    isDeleteConfirmationVisible: false,
    ...overrides,
  }
}

function fakeEvents() {
  return {
    handleTextChange: vi.fn<(text: string) => void>(),
    handleSaveClick: vi.fn<() => void>(),
    handleDeleteClick: vi.fn<() => void>(),
    handleDeleteConfirm: vi.fn<() => void>(),
    handleDeleteCancel: vi.fn<() => void>(),
    handleDismiss: vi.fn<() => void>(),
  } satisfies VerseNoteEvents
}

function renderEditor(state: VerseNoteState, events = fakeEvents(), isTop = true) {
  const content = (next: VerseNoteState) => (
    <ScreenVisibilityContext value={isTop}>
      <VerseNoteContent state={next} bookNames={bookNames} events={events} />
    </ScreenVisibilityContext>
  )
  const view = render(content(state))
  return {
    events,
    rerender: (next: VerseNoteState) => {
      view.rerender(content(next))
    },
  }
}

describe('VerseNoteContent', () => {
  it('shows a new note for the passage, with its text, and no delete button', () => {
    renderEditor(aNote())

    const dialog = screen.getByRole('dialog', { name: 'Note' })
    expect(dialog.textContent).toContain('John 3:16-17')
    expect(dialog.textContent).toContain('For God so loved the world')
    expect(screen.queryByRole('button', { name: 'Delete note' })).toBeNull()
    expect(screen.getByRole<HTMLButtonElement>('button', { name: 'Save' }).disabled).toBe(true)
  })

  it('sends what the user types, keeping it over the state that echoes it late', () => {
    const { events, rerender } = renderEditor(aNote())

    const field = screen.getByRole<HTMLTextAreaElement>('textbox', { name: 'Note' })
    fireEvent.change(field, { target: { value: 'Grace' } })
    fireEvent.change(field, { target: { value: 'Grace upon' } })
    rerender(aNote({ text: 'Grace', isSaveEnabled: true }))

    expect(events.handleTextChange.mock.calls).toEqual([['Grace'], ['Grace upon']])
    expect(field.value).toBe('Grace upon')
  })

  it('fills in a stored note when it loads', () => {
    const { rerender } = renderEditor(aNote({ isExisting: true }))

    rerender(aNote({ isExisting: true, text: 'Stored', isSaveEnabled: true }))

    expect(screen.getByRole<HTMLTextAreaElement>('textbox', { name: 'Edit note' }).value).toBe('Stored')
    expect(screen.getByRole('dialog', { name: 'Edit note' })).toBeTruthy()
  })

  it('saves once, ignoring a dismiss while the ViewModel saves', () => {
    const { events } = renderEditor(aNote({ text: 'Grace', isSaveEnabled: true }))

    fireEvent.click(screen.getByRole('button', { name: 'Save' }))
    fireEvent.click(screen.getByRole('button', { name: 'Save' }))
    fireEvent.keyDown(screen.getByRole('dialog'), { key: 'Escape' })

    expect(events.handleSaveClick).toHaveBeenCalledOnce()
    expect(events.handleDismiss).not.toHaveBeenCalled()
  })

  it('turns off deleting a stored note once Save is sent', () => {
    const { events } = renderEditor(aNote({ isExisting: true, text: 'Stored', isSaveEnabled: true }))
    const deleteButton = screen.getByRole<HTMLButtonElement>('button', { name: 'Delete note' })
    expect(deleteButton.disabled).toBe(false)

    fireEvent.click(screen.getByRole('button', { name: 'Save' }))
    fireEvent.click(deleteButton)

    expect(deleteButton.disabled).toBe(true)
    expect(events.handleDeleteClick).not.toHaveBeenCalled()
  })

  it('dismisses once from Cancel or Escape', () => {
    const { events } = renderEditor(aNote())

    fireEvent.click(screen.getByRole('button', { name: 'Cancel' }))
    fireEvent.keyDown(screen.getByRole('dialog'), { key: 'Escape' })

    expect(events.handleDismiss).toHaveBeenCalledOnce()
  })

  it('asks before deleting a stored note and sends the answer', () => {
    const { events, rerender } = renderEditor(aNote({ isExisting: true, text: 'Stored', isSaveEnabled: true }))

    fireEvent.click(screen.getByRole('button', { name: 'Delete note' }))
    expect(events.handleDeleteClick).toHaveBeenCalledOnce()
    rerender(aNote({ isExisting: true, text: 'Stored', isSaveEnabled: true, isDeleteConfirmationVisible: true }))
    const confirmation = screen.getByRole('alertdialog', { name: 'Delete the note on John 3:16-17?' })
    expect(confirmation.textContent).toContain('The text of this note will be deleted.')
    fireEvent.click(screen.getByRole('button', { name: 'Cancel' }))
    fireEvent.click(screen.getByRole('button', { name: 'Delete' }))
    fireEvent.click(screen.getByRole('button', { name: 'Delete' }))

    expect(events.handleDeleteCancel).toHaveBeenCalledOnce()
    expect(events.handleDeleteConfirm).toHaveBeenCalledOnce()
  })

  it('closes while a screen pushed over it covers it', () => {
    renderEditor(aNote(), fakeEvents(), false)

    expect(screen.queryByRole('dialog')).toBeNull()
  })

  it('shows its strings in the provider locale', () => {
    render(
      <I18nProvider locale="es">
        <VerseNoteContent state={aNote()} bookNames={bookNames} events={fakeEvents()} />
      </I18nProvider>,
    )

    expect(screen.getByRole('dialog', { name: 'Nota' })).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Guardar' })).toBeTruthy()
  })
})
