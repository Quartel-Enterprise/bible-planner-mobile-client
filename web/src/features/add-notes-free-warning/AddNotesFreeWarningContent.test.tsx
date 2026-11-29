import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import { AddNotesFreeWarningContent, type AddNotesFreeWarning } from './AddNotesFreeWarningContent'

function aWarning(type = 'verse') {
  return {
    maxFreeNotesAmount: 5,
    type,
    handleSubscribeClick: vi.fn<() => void>(),
    handleCancel: vi.fn<() => void>(),
  } satisfies AddNotesFreeWarning
}

describe('AddNotesFreeWarningContent', () => {
  it('says how many verse notes a free user can add', () => {
    render(<AddNotesFreeWarningContent warning={aWarning()} />)

    const dialog = screen.getByRole('alertdialog', { name: 'Upgrade to Pro' })
    expect(dialog.textContent).toContain('Free users can add up to 5 verse notes.')
  })

  it('says how many days a free user can add notes to', () => {
    render(<AddNotesFreeWarningContent warning={aWarning('day')} />)

    expect(screen.getByRole('alertdialog').textContent).toContain('Free users can add notes to up to 5 days.')
  })

  it('opens the plans once, ignoring a later cancel', () => {
    const warning = aWarning()
    render(<AddNotesFreeWarningContent warning={warning} />)

    fireEvent.click(screen.getByRole('button', { name: 'See Plans' }))
    fireEvent.keyDown(screen.getByRole('alertdialog'), { key: 'Escape' })

    expect(warning.handleSubscribeClick).toHaveBeenCalledOnce()
    expect(warning.handleCancel).not.toHaveBeenCalled()
  })

  it('cancels from its button or Escape, once', () => {
    const warning = aWarning()
    render(<AddNotesFreeWarningContent warning={warning} />)

    fireEvent.click(screen.getByRole('button', { name: 'Cancel' }))
    fireEvent.keyDown(screen.getByRole('alertdialog'), { key: 'Escape' })

    expect(warning.handleCancel).toHaveBeenCalledOnce()
  })

  it('shows its strings in the provider locale', () => {
    render(
      <I18nProvider locale="es">
        <AddNotesFreeWarningContent warning={aWarning()} />
      </I18nProvider>,
    )

    expect(screen.getByRole('button', { name: 'Ver Planes' })).toBeTruthy()
  })
})
