import { fireEvent, render, screen, within } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import { ContactSupportContent } from './ContactSupportContent'
import type { ContactSupport, ContactSupportEvents } from './model'

function aState(overrides: Partial<ContactSupport> = {}): ContactSupport {
  return {
    supportEmail: 'support@example.com',
    appVersion: '3.4.0',
    platform: 'web',
    language: 'pt-BR',
    accountEmail: 'ana@example.com',
    subscription: 'pro',
    ...overrides,
  }
}

function fakeEvents() {
  return {
    handleSendEmailClick: vi.fn<() => void>(),
    handleCopyEmailClick: vi.fn<() => void>(),
    handleDismiss: vi.fn<() => void>(),
  } satisfies ContactSupportEvents
}

function renderContent(state: ContactSupport | null, isEmailCopied = false, events = fakeEvents()) {
  render(<ContactSupportContent state={state} events={events} isEmailCopied={isEmailCopied} />)
  return events
}

/** The diagnostics list as label and value pairs. */
function diagnostics(): string[][] {
  const list = within(screen.getByRole('region', { name: 'Will be included in the email' }))
  return list.getAllByRole('term').map((term) => [term.textContent, term.nextElementSibling?.textContent ?? ''])
}

describe('ContactSupportContent', () => {
  it('shows a loading status before the first state', () => {
    renderContent(null)

    expect(screen.getByRole('dialog', { name: 'Contact support' })).toBeTruthy()
    expect(screen.getByText('Loading')).toBeTruthy()
  })

  it('lists what the email will include', () => {
    renderContent(aState())

    expect(screen.getByText('support@example.com')).toBeTruthy()
    expect(diagnostics()).toEqual([
      ['App version', '3.4.0'],
      ['Platform', 'Web'],
      ['Language', 'Portuguese (Brazil)'],
      ['Account', 'ana@example.com'],
      ['Subscription', 'Pro'],
    ])
  })

  it('says the account is not connected, and leaves out what is still loading', () => {
    renderContent(aState({ accountEmail: null, language: null, subscription: 'loading' }))

    expect(diagnostics()).toEqual([
      ['App version', '3.4.0'],
      ['Platform', 'Web'],
      ['Language', ''],
      ['Account', 'Not connected'],
      ['Subscription', ''],
    ])
  })

  it('opens the email and copies the address through the ViewModel', () => {
    const events = renderContent(aState())

    fireEvent.click(screen.getByRole('button', { name: 'Open email' }))
    for (const button of screen.getAllByRole('button', { name: 'Copy email address' })) fireEvent.click(button)

    expect(events.handleSendEmailClick).toHaveBeenCalledOnce()
    expect(events.handleCopyEmailClick).toHaveBeenCalledTimes(2)
  })

  it('says the address was copied', () => {
    renderContent(aState(), true)

    expect(screen.getByRole('status').textContent).toBe('Email copied to clipboard')
  })

  it('dismisses once, from Done or Escape', () => {
    const events = renderContent(aState())

    fireEvent.click(screen.getByRole('button', { name: 'Done' }))
    fireEvent.keyDown(screen.getByRole('dialog'), { key: 'Escape' })

    expect(events.handleDismiss).toHaveBeenCalledOnce()
  })

  it('shows its strings in the provider locale', () => {
    render(
      <I18nProvider locale="es">
        <ContactSupportContent state={aState({ platform: 'desktop' })} events={fakeEvents()} isEmailCopied={false} />
      </I18nProvider>,
    )

    expect(screen.getByRole('dialog', { name: 'Contactar soporte' })).toBeTruthy()
    expect(screen.getByText('Escritorio')).toBeTruthy()
  })
})
