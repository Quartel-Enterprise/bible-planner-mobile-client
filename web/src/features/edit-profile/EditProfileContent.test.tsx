import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import { EditProfileContent } from './EditProfileContent'
import { EditNameContent } from './EditNameContent'
import type { EditNameEvents, EditProfileEvents } from './model'

function fakeEvents() {
  return {
    handleChangeNameClick: vi.fn<() => void>(),
    handleChangeImageClick: vi.fn<() => void>(),
    handleDismiss: vi.fn<() => void>(),
  } satisfies EditProfileEvents
}

function fakeNameEvents() {
  return {
    handleSave: vi.fn<(name: string) => void>(),
    handleCancel: vi.fn<() => void>(),
  } satisfies EditNameEvents
}

describe('EditProfileContent', () => {
  it('opens the name or the photo, only the first pick', () => {
    const events = fakeEvents()
    render(<EditProfileContent events={events} />)

    expect(screen.getByRole('dialog', { name: 'Edit profile' })).toBeTruthy()
    fireEvent.click(screen.getByRole('button', { name: 'Change name' }))
    fireEvent.click(screen.getByRole('button', { name: 'Change image' }))
    fireEvent.click(screen.getByRole('button', { name: 'Done' }))

    expect(events.handleChangeNameClick).toHaveBeenCalledOnce()
    expect(events.handleChangeImageClick).not.toHaveBeenCalled()
    expect(events.handleDismiss).not.toHaveBeenCalled()
  })

  it('closes from Done', () => {
    const events = fakeEvents()
    render(
      <I18nProvider locale="es">
        <EditProfileContent events={events} />
      </I18nProvider>,
    )

    fireEvent.click(screen.getByRole('button', { name: 'Listo' }))

    expect(events.handleDismiss).toHaveBeenCalledOnce()
  })
})

describe('EditNameContent', () => {
  it('waits for the current name to load', () => {
    render(<EditNameContent state={{ isLoading: true, currentName: null }} events={fakeNameEvents()} />)

    expect(screen.queryByRole('alertdialog')).toBeNull()
  })

  it('starts from the current name, limited to 50 characters, and saves it', () => {
    const events = fakeNameEvents()
    render(<EditNameContent state={{ isLoading: false, currentName: 'Ana' }} events={events} />)

    const dialog = screen.getByRole('alertdialog', { name: 'Your name' })
    expect(dialog.textContent).toContain('How you want to be called in the app.')
    const field = screen.getByRole('textbox', { name: 'Type your name' })
    expect((field as HTMLInputElement).value).toBe('Ana')
    expect(field.getAttribute('maxlength')).toBe('50')
    fireEvent.change(field, { target: { value: 'Ana Souza' } })
    fireEvent.click(screen.getByRole('button', { name: 'Save' }))

    expect(events.handleSave).toHaveBeenCalledExactlyOnceWith('Ana Souza')
  })

  it('starts empty for a profile without a name, and cancels', () => {
    const events = fakeNameEvents()
    render(<EditNameContent state={{ isLoading: false, currentName: null }} events={events} />)

    expect(screen.getByRole<HTMLInputElement>('textbox').value).toBe('')
    expect(screen.getByRole<HTMLButtonElement>('button', { name: 'Save' }).disabled).toBe(true)
    fireEvent.click(screen.getByRole('button', { name: 'Cancel' }))

    expect(events.handleCancel).toHaveBeenCalledOnce()
    expect(events.handleSave).not.toHaveBeenCalled()
  })
})
