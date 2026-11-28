import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import { EditPlanStartDateContent, type EditPlanStartDateEvents } from './EditPlanStartDateContent'

function fakeEvents() {
  return {
    handleDateSelected: vi.fn<(date: string) => void>(),
    handleDismiss: vi.fn<() => void>(),
  } satisfies EditPlanStartDateEvents
}

function dateField(): HTMLInputElement {
  return screen.getByLabelText<HTMLInputElement>('Plan start date', { selector: 'input' })
}

describe('EditPlanStartDateContent', () => {
  it('stays closed while the stored date loads', () => {
    render(<EditPlanStartDateContent state={null} events={fakeEvents()} />)

    expect(screen.queryByRole('dialog')).toBeNull()
  })

  it('starts from the stored date and saves the picked one', () => {
    const events = fakeEvents()
    render(<EditPlanStartDateContent state={{ initialDate: '2026-01-10' }} events={events} />)

    expect(dateField().value).toBe('2026-01-10')
    fireEvent.change(dateField(), { target: { value: '2026-02-01' } })
    fireEvent.click(screen.getByRole('button', { name: 'OK' }))

    expect(events.handleDateSelected.mock.calls).toEqual([['2026-02-01']])
  })

  it('cannot save an emptied date', () => {
    const events = fakeEvents()
    render(<EditPlanStartDateContent state={{ initialDate: '2026-01-10' }} events={events} />)

    fireEvent.change(dateField(), { target: { value: '' } })

    expect(screen.getByRole<HTMLButtonElement>('button', { name: 'OK' }).disabled).toBe(true)
  })

  it('answers once: Escape after saving does not dismiss too', () => {
    const events = fakeEvents()
    render(<EditPlanStartDateContent state={{ initialDate: '2026-01-10' }} events={events} />)

    fireEvent.click(screen.getByRole('button', { name: 'OK' }))
    fireEvent.keyDown(screen.getByRole('dialog'), { key: 'Escape' })
    fireEvent.click(screen.getByRole('button', { name: 'Cancel' }))

    expect(events.handleDateSelected).toHaveBeenCalledOnce()
    expect(events.handleDismiss).not.toHaveBeenCalled()
  })

  it('dismisses from Cancel', () => {
    const events = fakeEvents()
    render(<EditPlanStartDateContent state={{ initialDate: '2026-01-10' }} events={events} />)

    fireEvent.click(screen.getByRole('button', { name: 'Cancel' }))

    expect(events.handleDismiss).toHaveBeenCalledOnce()
  })

  it('shows its strings in the provider locale', () => {
    render(
      <I18nProvider locale="es">
        <EditPlanStartDateContent state={{ initialDate: '2026-01-10' }} events={fakeEvents()} />
      </I18nProvider>,
    )

    expect(screen.getByRole('dialog', { name: 'Fecha de inicio del plan' })).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Aceptar' })).toBeTruthy()
  })
})
