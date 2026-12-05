import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import { LogoutContent } from './LogoutContent'
import type { LogoutEvents, LogoutState } from './model'

function fakeEvents() {
  return {
    handleConfirm: vi.fn<() => void>(),
    handleForceLogout: vi.fn<() => void>(),
    handleCancel: vi.fn<() => void>(),
    handleDismiss: vi.fn<() => void>(),
  } satisfies LogoutEvents
}

const idle: LogoutState = { status: 'idle', phase: null }

function renderContent(state: LogoutState | null, errorCount = 0, events = fakeEvents()) {
  const view = render(<LogoutContent state={state} errorCount={errorCount} events={events} />)
  const rerender = (next: LogoutState, nextErrorCount = errorCount) => {
    view.rerender(<LogoutContent state={next} errorCount={nextErrorCount} events={events} />)
  }
  return { events, rerender }
}

describe('LogoutContent', () => {
  it('asks before signing out, and confirms once', () => {
    const { events } = renderContent(idle)

    expect(screen.getByRole('alertdialog', { name: 'Sign out' }).textContent).toContain(
      'Are you sure you want to sign out of your account?',
    )
    fireEvent.click(screen.getByRole('button', { name: 'Sign out' }))
    fireEvent.keyDown(screen.getByRole('alertdialog'), { key: 'Escape' })

    expect(events.handleConfirm).toHaveBeenCalledOnce()
    expect(events.handleDismiss).not.toHaveBeenCalled()
  })

  it('cancels from its button', () => {
    const { events } = renderContent(idle)

    fireEvent.click(screen.getByRole('button', { name: 'Cancel' }))

    expect(events.handleCancel).toHaveBeenCalledOnce()
    expect(events.handleDismiss).not.toHaveBeenCalled()
  })

  it('sends the dismiss event on Escape', () => {
    const { events } = renderContent(idle)

    fireEvent.keyDown(screen.getByRole('alertdialog'), { key: 'Escape' })

    expect(events.handleDismiss).toHaveBeenCalledOnce()
  })

  it('shows each phase while signing out, without actions, ignoring Escape', () => {
    const { events, rerender } = renderContent({ status: 'loading', phase: 'syncing' })

    expect(screen.getByRole('status').textContent).toBe('Syncing your progress…')
    expect(screen.queryByRole('button')).toBeNull()
    fireEvent.keyDown(screen.getByRole('alertdialog'), { key: 'Escape' })
    rerender({ status: 'loading', phase: 'ending_session' })

    expect(screen.getByRole('status').textContent).toBe('Ending session…')
    expect(events.handleDismiss).not.toHaveBeenCalled()
  })

  it('offers to sign out anyway when the pending changes could not sync, whatever they are', () => {
    const { events, rerender } = renderContent(idle)
    fireEvent.click(screen.getByRole('button', { name: 'Sign out' }))
    rerender({ status: 'loading', phase: 'syncing' })
    rerender({ status: 'pending_changes_error', phase: null })

    expect(screen.getByRole('alertdialog', { name: "Couldn't sign out" }).textContent).toContain(
      "We couldn't sync your latest changes before signing out.",
    )
    fireEvent.click(screen.getByRole('button', { name: 'Sign out anyway' }))

    expect(events.handleForceLogout).toHaveBeenCalledOnce()
  })

  it('shows a failure and asks again', () => {
    const { events, rerender } = renderContent(idle)
    fireEvent.click(screen.getByRole('button', { name: 'Sign out' }))
    rerender(idle, 1)

    expect(screen.getByRole('alert').textContent).toBe("Couldn't sign out. Please try again.")
    fireEvent.click(screen.getByRole('button', { name: 'Sign out' }))

    expect(events.handleConfirm).toHaveBeenCalledTimes(2)
  })

  it('shows its strings in the provider locale', () => {
    render(
      <I18nProvider locale="pt-BR">
        <LogoutContent state={idle} errorCount={0} events={fakeEvents()} />
      </I18nProvider>,
    )

    expect(screen.getByRole('alertdialog', { name: 'Sair da conta' })).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Sair' })).toBeTruthy()
  })
})
