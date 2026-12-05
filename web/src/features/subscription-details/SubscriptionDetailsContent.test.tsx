import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import type { SubscriptionDetailsEvents, SubscriptionDetailsState } from './model'
import { SubscriptionDetailsContent } from './SubscriptionDetailsContent'

function fakeEvents() {
  return {
    handleManageSubscription: vi.fn<() => void>(),
    handleClose: vi.fn<() => void>(),
    handleNothingToShow: vi.fn<() => void>(),
  } satisfies SubscriptionDetailsEvents
}

function aState(overrides: Partial<SubscriptionDetailsState> = {}): SubscriptionDetailsState {
  return {
    status: 'loaded',
    planType: 'annual',
    purchaseDate: '2026-01-31T07:05',
    expirationDate: '2027-01-31T07:05',
    willRenew: true,
    store: 'web',
    ...overrides,
  }
}

describe('SubscriptionDetailsContent', () => {
  it('shows the plan, its dates and where it was bought', () => {
    render(<SubscriptionDetailsContent state={aState()} events={fakeEvents()} />)

    const dialog = screen.getByRole('dialog', { name: 'Subscription Status' })
    expect(dialog.textContent).toContain('Pro / Annual Plan')
    expect(dialog.textContent).toContain('Jan 31, 2026')
    expect(dialog.textContent).toContain('Renews')
    expect(dialog.textContent).toContain('Website')
  })

  it('says when it expires instead of renewing, leaving out what is unknown', () => {
    render(
      <SubscriptionDetailsContent
        state={aState({ willRenew: false, purchaseDate: null, store: null })}
        events={fakeEvents()}
      />,
    )

    const dialog = screen.getByRole('dialog')
    expect(dialog.textContent).toContain('Expires')
    expect(dialog.textContent).not.toContain('Purchase Date')
    expect(dialog.textContent).not.toContain('Origin')
  })

  it('opens the store of a Google Play subscription, leaving the dialog open', () => {
    const events = fakeEvents()
    render(<SubscriptionDetailsContent state={aState({ store: 'play_store' })} events={events} />)

    fireEvent.click(screen.getByRole('button', { name: /^Manage subscription/ }))

    expect(events.handleManageSubscription).toHaveBeenCalledOnce()
    expect(events.handleClose).not.toHaveBeenCalled()
  })

  it('names the App Store for a subscription made there, and offers nothing for the website or an unknown store', () => {
    const { rerender } = render(
      <SubscriptionDetailsContent state={aState({ store: 'app_store' })} events={fakeEvents()} />,
    )
    expect(screen.getByText('To change or cancel, use the App Store, where the subscription was made.')).toBeTruthy()
    expect(screen.queryByRole('button', { name: /Manage subscription/ })).toBeNull()

    for (const store of ['web', null]) {
      rerender(<SubscriptionDetailsContent state={aState({ store })} events={fakeEvents()} />)
      expect(screen.queryByRole('button', { name: /Manage subscription/ })).toBeNull()
      expect(screen.queryByText(/To change or cancel/)).toBeNull()
    }
  })

  it('tells when there is no subscription to show', () => {
    render(<SubscriptionDetailsContent state={aState({ status: 'error' })} events={fakeEvents()} />)

    expect(screen.getByRole('dialog').textContent).toContain('Something went wrong. Please try again.')
  })

  it('closes once, from Close or Escape', () => {
    const events = fakeEvents()
    render(<SubscriptionDetailsContent state={null} events={events} />)

    fireEvent.click(screen.getByRole('button', { name: 'Close' }))
    fireEvent.keyDown(screen.getByRole('dialog'), { key: 'Escape' })

    expect(events.handleClose).toHaveBeenCalledOnce()
    expect(events.handleNothingToShow).not.toHaveBeenCalled()
  })

  it('closes without a dismissal when there is no subscription to show', () => {
    const events = fakeEvents()
    render(<SubscriptionDetailsContent state={aState({ status: 'error' })} events={events} />)

    fireEvent.click(screen.getByRole('button', { name: 'Close' }))
    fireEvent.keyDown(screen.getByRole('dialog'), { key: 'Escape' })

    expect(events.handleNothingToShow).toHaveBeenCalledOnce()
    expect(events.handleClose).not.toHaveBeenCalled()
  })

  it('shows its strings in the provider locale', () => {
    render(
      <I18nProvider locale="pt-BR">
        <SubscriptionDetailsContent state={aState({ planType: 'monthly' })} events={fakeEvents()} />
      </I18nProvider>,
    )

    expect(screen.getByRole('dialog', { name: 'Status da Assinatura' }).textContent).toContain('Pro / Plano Mensal')
    expect(screen.getByRole('button', { name: 'Fechar' })).toBeTruthy()
  })
})
