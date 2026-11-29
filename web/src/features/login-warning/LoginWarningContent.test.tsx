import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import { messages } from '@/i18n/messages'
import { loginWarningMessage } from './format'
import { LoginWarningContent, type LoginWarningEvents } from './LoginWarningContent'

function fakeEvents() {
  return {
    handleLogin: vi.fn<() => void>(),
    handleDismiss: vi.fn<() => void>(),
  } satisfies LoginWarningEvents
}

describe('LoginWarningContent', () => {
  it('tells why it asks to log in', () => {
    render(<LoginWarningContent reason="preferences_theme" events={fakeEvents()} />)

    const dialog = screen.getByRole('alertdialog', { name: 'Login required' })
    expect(dialog.textContent).toContain('Log in first to keep your theme synced across all your devices.')
  })

  it('logs in once, ignoring a later Escape', () => {
    const events = fakeEvents()
    render(<LoginWarningContent reason="purchase" events={events} />)

    fireEvent.click(screen.getByRole('button', { name: 'Log in' }))
    fireEvent.keyDown(screen.getByRole('alertdialog'), { key: 'Escape' })

    expect(events.handleLogin).toHaveBeenCalledOnce()
    expect(events.handleDismiss).not.toHaveBeenCalled()
  })

  it('dismisses from Not now or Escape, once', () => {
    const events = fakeEvents()
    render(<LoginWarningContent reason="purchase" events={events} />)

    fireEvent.keyDown(screen.getByRole('alertdialog'), { key: 'Escape' })
    fireEvent.click(screen.getByRole('button', { name: 'Not now' }))

    expect(events.handleDismiss).toHaveBeenCalledOnce()
  })

  it('shows its strings in the provider locale', () => {
    render(
      <I18nProvider locale="pt-BR">
        <LoginWarningContent reason="ai_chat" events={fakeEvents()} />
      </I18nProvider>,
    )

    expect(screen.getByRole('alertdialog', { name: 'Login necessário' })).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Fazer login' })).toBeTruthy()
  })
})

describe('loginWarningMessage', () => {
  it('shares the day study message with the chapter study and falls back to the purchase one', () => {
    const strings = messages.en.loginWarning

    expect(loginWarningMessage('chapter_study', strings)).toBe(strings.messages.day_study)
    expect(loginWarningMessage('new_reason', strings)).toBe(strings.messages.purchase)
  })
})
