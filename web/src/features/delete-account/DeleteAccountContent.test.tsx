import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import { DeleteAccountContent } from './DeleteAccountContent'
import type { DeleteAccountEvents, DeleteAccountState } from './model'

function fakeEvents() {
  return {
    handleConfirmationTextChange: vi.fn<(text: string) => void>(),
    handleConfirm: vi.fn<() => void>(),
    handleCancel: vi.fn<() => void>(),
    handleDismiss: vi.fn<() => void>(),
  } satisfies DeleteAccountEvents
}

function aState(overrides: Partial<DeleteAccountState> = {}): DeleteAccountState {
  return {
    status: 'idle',
    phase: null,
    confirmationText: '',
    isConfirmEnabled: false,
    subscriptionStore: null,
    confirmationKeyword: 'DELETE',
    ...overrides,
  }
}

function renderContent(state: DeleteAccountState, errorCount = 0, events = fakeEvents()) {
  const view = render(<DeleteAccountContent state={state} errorCount={errorCount} events={events} />)
  const rerender = (next: DeleteAccountState, nextErrorCount = errorCount) => {
    view.rerender(<DeleteAccountContent state={next} errorCount={nextErrorCount} events={events} />)
  }
  return { events, rerender }
}

describe('DeleteAccountContent', () => {
  it('lists what goes and asks for the keyword, sending what the user types', () => {
    const { events } = renderContent(aState())

    const dialog = screen.getByRole('alertdialog', { name: 'Delete your account?' })
    expect(dialog.textContent).toContain('Highlights, notes and AI conversations')
    expect(dialog.textContent).not.toContain('Pro subscription')
    const field = screen.getByRole('textbox', { name: 'Type DELETE to confirm' })
    expect(document.activeElement).toBe(field)
    fireEvent.change(field, { target: { value: 'dele' } })

    expect(events.handleConfirmationTextChange).toHaveBeenCalledExactlyOnceWith('dele')
    expect((field as HTMLInputElement).value).toBe('dele')
  })

  it('shows a loading bar instead of the keyword until it arrives', () => {
    renderContent(aState({ confirmationKeyword: null }))

    const field = screen.getByRole('textbox', { name: 'Loading' })
    expect(field.getAttribute('placeholder')).toBeNull()
    expect(screen.getByRole('alertdialog').textContent).not.toContain('Type')
  })

  it('keeps Delete off until the ViewModel accepts the keyword', () => {
    const { events, rerender } = renderContent(aState())
    const confirm = screen.getByRole('button', { name: 'Delete account' })
    expect((confirm as HTMLButtonElement).disabled).toBe(true)
    fireEvent.submit(confirm)
    expect(events.handleConfirm).not.toHaveBeenCalled()

    rerender(aState({ confirmationText: 'delete', isConfirmEnabled: true }))
    fireEvent.click(screen.getByRole('button', { name: 'Delete account' }))

    expect(events.handleConfirm).toHaveBeenCalledOnce()
  })

  it('warns a Pro subscriber to cancel in their store first', () => {
    renderContent(aState({ subscriptionStore: 'play_store' }))

    expect(screen.getByRole('alertdialog').textContent).toContain(
      'Your Pro subscription is not cancelled automatically. Cancel it on Google Play before deleting your account.',
    )
  })

  it('shows each phase while deleting, ignoring Escape, then the account deleted', () => {
    const { events, rerender } = renderContent(aState({ status: 'deleting', phase: 'deleting_data' }))

    expect(screen.getByRole('status').textContent).toBe('Removing your data…')
    fireEvent.keyDown(screen.getByRole('alertdialog'), { key: 'Escape' })
    rerender(aState({ status: 'deleting', phase: 'closing_account' }))
    expect(screen.getByRole('status').textContent).toBe('Closing your account…')
    rerender(aState({ status: 'deleted' }))

    expect(screen.getByRole('status').textContent).toBe('Account deleted')
    expect(events.handleDismiss).not.toHaveBeenCalled()
  })

  it('shows a failure and asks again', () => {
    const enabled = aState({ confirmationText: 'DELETE', isConfirmEnabled: true })
    const { events, rerender } = renderContent(enabled)
    fireEvent.click(screen.getByRole('button', { name: 'Delete account' }))
    rerender(enabled, 1)

    expect(screen.getByRole('alert').textContent).toBe('We could not delete your account. Please try again.')
    fireEvent.click(screen.getByRole('button', { name: 'Delete account' }))

    expect(events.handleConfirm).toHaveBeenCalledTimes(2)
  })

  it('tells cancel from Escape', () => {
    const { events } = renderContent(aState())

    fireEvent.keyDown(screen.getByRole('alertdialog'), { key: 'Escape' })
    fireEvent.click(screen.getByRole('button', { name: 'Cancel' }))

    expect(events.handleDismiss).toHaveBeenCalledOnce()
    expect(events.handleCancel).not.toHaveBeenCalled()
  })

  it('shows its strings in the provider locale', () => {
    render(
      <I18nProvider locale="es">
        <DeleteAccountContent state={aState({ confirmationKeyword: 'ELIMINAR' })} errorCount={0} events={fakeEvents()} />
      </I18nProvider>,
    )

    expect(screen.getByRole('alertdialog', { name: '¿Eliminar tu cuenta?' })).toBeTruthy()
    expect(screen.getByRole('textbox', { name: 'Escribe ELIMINAR para confirmar' })).toBeTruthy()
  })
})
