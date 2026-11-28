import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import { messages } from '@/i18n/messages'
import { loginErrorText } from './format'
import { LoginContent } from './LoginContent'
import type { LoginEvents, LoginLinks, LoginState } from './model'

const links: LoginLinks = {
  termsOfServiceUrl: 'https://example.com/terms',
  privacyPolicyUrl: 'https://example.com/privacy',
}

function fakeEvents() {
  return {
    handleProviderClick: vi.fn<(provider: string) => void>(),
    handleNotNow: vi.fn<() => void>(),
    handleDismiss: vi.fn<() => void>(),
  } satisfies LoginEvents
}

function aState(overrides: Partial<LoginState> = {}): LoginState {
  return { providers: ['google', 'apple'], loadingProvider: null, error: null, ...overrides }
}

describe('LoginContent', () => {
  it('offers each provider in the order given and starts the one clicked', () => {
    const events = fakeEvents()
    render(<LoginContent state={aState({ providers: ['apple', 'google'] })} links={links} events={events} />)

    const buttons = screen.getAllByRole('button', { name: /Continue with/ })
    expect(buttons.map((button) => button.textContent)).toEqual(['Continue with Apple', 'Continue with Google'])
    fireEvent.click(screen.getByRole('button', { name: 'Continue with Google' }))

    expect(events.handleProviderClick.mock.calls).toEqual([['google']])
  })

  it('shows the provider starting as busy and turns every provider off meanwhile', () => {
    render(<LoginContent state={aState({ loadingProvider: 'google' })} links={links} events={fakeEvents()} />)

    const google = screen.getByRole<HTMLButtonElement>('button', { name: 'Continue with Google' })
    expect(google.getAttribute('aria-busy')).toBe('true')
    expect(google.disabled).toBe(true)
    expect(screen.getByRole<HTMLButtonElement>('button', { name: 'Continue with Apple' }).disabled).toBe(true)
  })

  it('turns the providers back on when the page comes back from the back-forward cache', () => {
    const events = fakeEvents()
    render(<LoginContent state={aState({ loadingProvider: 'google' })} links={links} events={events} />)

    fireEvent(window, new PageTransitionEvent('pageshow', { persisted: true }))

    const google = screen.getByRole<HTMLButtonElement>('button', { name: 'Continue with Google' })
    expect(google.disabled).toBe(false)
    expect(google.getAttribute('aria-busy')).toBe('false')
    fireEvent.click(google)
    expect(events.handleProviderClick.mock.calls).toEqual([['google']])
  })

  it('keeps the providers off when the page shows without the back-forward cache', () => {
    render(<LoginContent state={aState({ loadingProvider: 'google' })} links={links} events={fakeEvents()} />)

    fireEvent(window, new PageTransitionEvent('pageshow', { persisted: false }))

    expect(screen.getByRole<HTMLButtonElement>('button', { name: 'Continue with Apple' }).disabled).toBe(true)
  })

  it('announces the error of the last try', () => {
    render(<LoginContent state={aState({ error: 'connection' })} links={links} events={fakeEvents()} />)

    expect(screen.getByRole('alert').textContent).toBe('Connection timed out. Check your internet and try again.')
  })

  it('shows a loading status until the state comes', () => {
    render(<LoginContent state={null} links={links} events={fakeEvents()} />)

    expect(screen.getByRole('status').textContent).toBe('Loading')
    expect(screen.queryByRole('button', { name: /Continue with/ })).toBeNull()
  })

  it('links the terms and the privacy policy in a new tab', () => {
    render(<LoginContent state={aState()} links={links} events={fakeEvents()} />)

    const terms = screen.getByRole('link', { name: /Terms of Service/ })
    expect(terms.getAttribute('href')).toBe('https://example.com/terms')
    expect(terms.getAttribute('target')).toBe('_blank')
    expect(screen.getByRole('link', { name: /Privacy Policy/ }).getAttribute('href')).toBe('https://example.com/privacy')
  })

  it('leaves once, from Not now or Done', () => {
    const events = fakeEvents()
    render(<LoginContent state={aState()} links={links} events={events} />)

    fireEvent.click(screen.getByRole('button', { name: 'Not now' }))
    fireEvent.click(screen.getByRole('button', { name: 'Done' }))

    expect(events.handleNotNow).toHaveBeenCalledOnce()
    expect(events.handleDismiss).not.toHaveBeenCalled()
  })

  it('shows its strings in the provider locale', () => {
    render(
      <I18nProvider locale="es">
        <LoginContent state={aState()} links={links} events={fakeEvents()} />
      </I18nProvider>,
    )

    expect(screen.getByRole('dialog', { name: 'Iniciar sesión' })).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Continuar con Google' })).toBeTruthy()
  })
})

describe('loginErrorText', () => {
  it('reads an unknown error as the generic one', () => {
    const strings = messages.en.login

    expect(loginErrorText('email_required', strings)).toBe(strings.errors.email_required)
    expect(loginErrorText('rate_limited', strings)).toBe(strings.errors.generic)
  })
})
