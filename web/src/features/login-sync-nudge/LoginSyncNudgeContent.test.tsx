import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import { LoginSyncNudgeContent, type LoginSyncNudgeEvents } from './LoginSyncNudgeContent'

function fakeEvents() {
  return {
    handleDontShowAgainToggle: vi.fn<(isChecked: boolean) => void>(),
    handleLogin: vi.fn<() => void>(),
    handleNotNow: vi.fn<() => void>(),
    handleDismiss: vi.fn<() => void>(),
  } satisfies LoginSyncNudgeEvents
}

describe('LoginSyncNudgeContent', () => {
  it('toggles the labelled checkbox to the value it moves to', () => {
    const events = fakeEvents()
    render(<LoginSyncNudgeContent isDontShowAgainChecked events={events} />)

    const checkbox = screen.getByRole('checkbox', { name: "Don't show again" })
    expect(checkbox.getAttribute('aria-checked')).toBe('true')
    fireEvent.click(checkbox)

    expect(events.handleDontShowAgainToggle.mock.calls).toEqual([[false]])
  })

  it('tells Not now apart from Escape, sending only the first', () => {
    const events = fakeEvents()
    render(<LoginSyncNudgeContent isDontShowAgainChecked={false} events={events} />)

    fireEvent.keyDown(screen.getByRole('alertdialog', { name: 'Save your progress' }), { key: 'Escape' })
    fireEvent.click(screen.getByRole('button', { name: 'Not now' }))

    expect(events.handleDismiss).toHaveBeenCalledOnce()
    expect(events.handleNotNow).not.toHaveBeenCalled()
  })

  it('logs in from its button', () => {
    const events = fakeEvents()
    render(<LoginSyncNudgeContent isDontShowAgainChecked={false} events={events} />)

    fireEvent.click(screen.getByRole('button', { name: 'Log in' }))

    expect(events.handleLogin).toHaveBeenCalledOnce()
  })

  it('shows its strings in the provider locale', () => {
    render(
      <I18nProvider locale="es">
        <LoginSyncNudgeContent isDontShowAgainChecked={false} events={fakeEvents()} />
      </I18nProvider>,
    )

    expect(screen.getByRole('alertdialog', { name: 'Guarda tu progreso' })).toBeTruthy()
    expect(screen.getByRole('checkbox', { name: 'No volver a mostrar' })).toBeTruthy()
  })
})
