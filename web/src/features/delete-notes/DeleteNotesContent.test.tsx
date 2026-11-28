import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import { DeleteNotesContent, type DeleteNotesEvents } from './DeleteNotesContent'

function fakeEvents() {
  return {
    handleConfirm: vi.fn<() => void>(),
    handleCancel: vi.fn<() => void>(),
  } satisfies DeleteNotesEvents
}

describe('DeleteNotesContent', () => {
  it('asks before deleting the day\'s notes', () => {
    render(<DeleteNotesContent events={fakeEvents()} />)

    const dialog = screen.getByRole('alertdialog', { name: 'Delete Notes' })
    expect(dialog.textContent).toContain('Are you sure you want to delete the notes for this day?')
  })

  it('confirms once, ignoring a later cancel while the ViewModel deletes', () => {
    const events = fakeEvents()
    render(<DeleteNotesContent events={events} />)

    fireEvent.click(screen.getByRole('button', { name: 'Delete' }))
    fireEvent.keyDown(screen.getByRole('alertdialog'), { key: 'Escape' })

    expect(events.handleConfirm).toHaveBeenCalledOnce()
    expect(events.handleCancel).not.toHaveBeenCalled()
    expect(screen.getByRole('alertdialog')).toBeTruthy()
  })

  it('cancels from its button or Escape, once', () => {
    const events = fakeEvents()
    render(<DeleteNotesContent events={events} />)

    fireEvent.keyDown(screen.getByRole('alertdialog'), { key: 'Escape' })
    fireEvent.click(screen.getByRole('button', { name: 'Cancel' }))

    expect(events.handleCancel).toHaveBeenCalledOnce()
    expect(events.handleConfirm).not.toHaveBeenCalled()
  })

  it('shows its strings in the provider locale', () => {
    render(
      <I18nProvider locale="pt-BR">
        <DeleteNotesContent events={fakeEvents()} />
      </I18nProvider>,
    )

    expect(screen.getByRole('alertdialog', { name: 'Excluir Notas' })).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Excluir' })).toBeTruthy()
  })
})
