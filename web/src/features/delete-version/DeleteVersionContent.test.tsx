import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import { DeleteVersionContent, type DeleteVersionEvents } from './DeleteVersionContent'

function fakeEvents() {
  return {
    handleConfirm: vi.fn<() => void>(),
    handleCancel: vi.fn<() => void>(),
  } satisfies DeleteVersionEvents
}

describe('DeleteVersionContent', () => {
  it('asks before deleting the downloaded version', () => {
    render(<DeleteVersionContent isDeleting={false} events={fakeEvents()} />)

    const dialog = screen.getByRole('alertdialog', { name: 'Delete Bible Version' })
    expect(dialog.textContent).toContain('Are you sure you want to delete this downloaded version?')
    expect(screen.queryByRole('status')).toBeNull()
  })

  it('confirms the deletion', () => {
    const events = fakeEvents()
    render(<DeleteVersionContent isDeleting={false} events={events} />)

    fireEvent.click(screen.getByRole('button', { name: 'Delete' }))

    expect(events.handleConfirm).toHaveBeenCalledOnce()
    expect(events.handleCancel).not.toHaveBeenCalled()
  })

  it('takes no other answer while the deletion runs', () => {
    const events = fakeEvents()
    render(<DeleteVersionContent isDeleting events={events} />)

    expect(screen.getByRole('status').textContent).toBe('Loading')
    expect(screen.getByRole<HTMLButtonElement>('button', { name: 'Delete' }).disabled).toBe(true)
    expect(screen.getByRole<HTMLButtonElement>('button', { name: 'Cancel' }).disabled).toBe(true)
    fireEvent.keyDown(screen.getByRole('alertdialog'), { key: 'Escape' })

    expect(events.handleCancel).not.toHaveBeenCalled()
    expect(events.handleConfirm).not.toHaveBeenCalled()
  })

  it('lets the user try again once a failed deletion ends', () => {
    const events = fakeEvents()
    const { rerender } = render(<DeleteVersionContent isDeleting={false} events={events} />)
    fireEvent.click(screen.getByRole('button', { name: 'Delete' }))

    rerender(<DeleteVersionContent isDeleting events={events} />)
    rerender(<DeleteVersionContent isDeleting={false} events={events} />)
    fireEvent.click(screen.getByRole('button', { name: 'Delete' }))

    expect(events.handleConfirm).toHaveBeenCalledTimes(2)
  })

  it('stays usable when a deletion fails before its deleting state is ever seen', () => {
    const events = fakeEvents()
    render(<DeleteVersionContent isDeleting={false} events={events} />)

    fireEvent.click(screen.getByRole('button', { name: 'Delete' }))

    expect(screen.queryByRole('status')).toBeNull()
    expect(screen.getByRole<HTMLButtonElement>('button', { name: 'Delete' }).disabled).toBe(false)
    fireEvent.click(screen.getByRole('button', { name: 'Delete' }))
    fireEvent.keyDown(screen.getByRole('alertdialog'), { key: 'Escape' })
    expect(events.handleConfirm).toHaveBeenCalledTimes(2)
    expect(events.handleCancel).toHaveBeenCalledOnce()
  })

  it('cancels from its button or Escape, once', () => {
    const events = fakeEvents()
    render(<DeleteVersionContent isDeleting={false} events={events} />)

    fireEvent.keyDown(screen.getByRole('alertdialog'), { key: 'Escape' })
    fireEvent.click(screen.getByRole('button', { name: 'Cancel' }))

    expect(events.handleCancel).toHaveBeenCalledOnce()
    expect(events.handleConfirm).not.toHaveBeenCalled()
  })

  it('shows its strings in the provider locale', () => {
    render(
      <I18nProvider locale="es">
        <DeleteVersionContent isDeleting={false} events={fakeEvents()} />
      </I18nProvider>,
    )

    expect(screen.getByRole('alertdialog', { name: 'Eliminar Versión de la Biblia' })).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Eliminar' })).toBeTruthy()
  })
})
