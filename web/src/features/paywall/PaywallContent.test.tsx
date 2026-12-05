import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import { ScreenIdContext, ScreenLabels, ScreenLabelsContext, ScreenPathContext } from '@/navigation/screenPath'
import { messages } from '@/i18n/messages'
import { featureText, paywallErrorText, selectedPlanPrice } from './format'
import type { PaywallEvents, PaywallState } from './model'
import { PaywallContent } from './PaywallContent'

function fakeEvents() {
  return {
    handlePlanSelect: vi.fn<(type: string) => void>(),
    handleSubscribe: vi.fn<() => void>(),
    handleRestore: vi.fn<() => void>(),
    handleBack: vi.fn<() => void>(),
  } satisfies PaywallEvents
}

function aState(overrides: Partial<PaywallState> = {}): PaywallState {
  return {
    status: 'success',
    plans: [
      { type: 'annual', isSelected: true, priceDescription: '$29.99', savePercentage: 50 },
      { type: 'monthly', isSelected: false, priceDescription: '$4.99', savePercentage: null },
    ],
    features: [
      { key: 'ai_day_study', maxFreeNotes: null },
      { key: 'unlimited_notes', maxFreeNotes: 5 },
    ],
    isPurchasing: false,
    storeName: 'Stripe',
    ...overrides,
  }
}

describe('PaywallContent', () => {
  it('lists the plans with their prices and savings, the selected one checked', () => {
    render(<PaywallContent state={aState()} events={fakeEvents()} />)

    const annual = screen.getByRole('radio', { name: /Annual/ })
    expect(annual.getAttribute('aria-checked')).toBe('true')
    expect(screen.getByText('SAVE 50%')).toBeTruthy()
    expect(screen.getByRole('radio', { name: /Monthly/ }).getAttribute('aria-checked')).toBe('false')
  })

  it('selects the plan clicked', () => {
    const events = fakeEvents()
    render(<PaywallContent state={aState()} events={events} />)

    fireEvent.click(screen.getByRole('radio', { name: /Monthly/ }))

    expect(events.handlePlanSelect.mock.calls).toEqual([['monthly']])
  })

  it('lists what Pro unlocks, with the free note limit', () => {
    render(<PaywallContent state={aState()} events={fakeEvents()} />)

    const list = screen.getByRole('region', { name: 'WHAT YOU UNLOCK' })
    expect(list.textContent).toContain('Unlimited AI daily study')
    expect(list.textContent).toContain('Free plan limited to 5 notes.')
  })

  it('subscribes to the selected plan, naming its price, and restores', () => {
    const events = fakeEvents()
    render(<PaywallContent state={aState()} events={events} />)

    fireEvent.click(screen.getByRole('button', { name: /Subscribe · \$29\.99\/year/ }))
    fireEvent.click(screen.getByRole('button', { name: 'Restore your purchase.' }))

    expect(events.handleSubscribe).toHaveBeenCalledOnce()
    expect(events.handleRestore).toHaveBeenCalledOnce()
    expect(screen.getByText('Secure payment via Stripe. Cancel anytime.')).toBeTruthy()
  })

  it('turns the actions off while a purchase runs', () => {
    render(<PaywallContent state={aState({ isPurchasing: true })} events={fakeEvents()} />)

    const busy = screen.getAllByRole<HTMLButtonElement>('button').find((button) => button.getAttribute('aria-busy') === 'true')
    expect(busy?.disabled).toBe(true)
    expect(screen.getByRole<HTMLButtonElement>('button', { name: 'Restore your purchase.' }).disabled).toBe(true)
  })

  it('tells when the plans did not load, offering no plan', () => {
    render(<PaywallContent state={aState({ status: 'error', plans: [], features: [] })} events={fakeEvents()} />)

    expect(screen.getByRole('alert').textContent).toBe('Unable to load subscription options. Please try again later.')
    expect(screen.queryByRole('radio')).toBeNull()
  })

  it('shows the shapes of the plans under the title until they load, offering nothing yet', () => {
    render(<PaywallContent state={null} events={null} />)

    expect(screen.getByRole('status').textContent).toBe('Loading')
    expect(screen.getByRole('heading', { level: 1 }).textContent).toBe('Become Pro')
    expect(screen.getByRole('heading', { name: 'Choose your plan' })).toBeTruthy()
    expect(screen.queryByRole('radio')).toBeNull()
    expect(screen.queryByRole('button', { name: /Subscribe/ })).toBeNull()
  })

  it('says where it is, names itself and goes back once through its own event', () => {
    const events = fakeEvents()
    const labels = new ScreenLabels()
    labels.set('main', 'Profile')
    render(
      <ScreenLabelsContext value={labels}>
        <ScreenPathContext value={{ ids: ['main', 'paywall'], labels, popTo: vi.fn() }}>
          <ScreenIdContext value="paywall">
            <PaywallContent state={aState()} events={events} />
          </ScreenIdContext>
        </ScreenPathContext>
      </ScreenLabelsContext>,
    )

    expect(screen.getByRole('navigation', { name: 'You are here' }).textContent).toBe('ProfileBecome Pro')
    expect(labels.snapshot().get('paywall')).toBe('Become Pro')
    expect(labels.isSentOnAnyLeave('paywall')).toBe(true)
    labels.back('paywall')?.()
    labels.back('paywall')?.()

    expect(events.handleBack).toHaveBeenCalledOnce()
  })

  it('marks what the annual plan saves with a neutral pill and keeps one filled button', () => {
    render(<PaywallContent state={aState()} events={fakeEvents()} />)

    expect(screen.getByText('SAVE 50%').className).toContain('bg-secondary')
    const filled = screen.getAllByRole('button').filter((button) => button.className.split(' ').includes('bg-primary'))
    expect(filled.map((button) => button.textContent)).toEqual(['Subscribe · $29.99/year'])
  })

  it('shows its strings in the provider locale', () => {
    render(
      <I18nProvider locale="pt-BR">
        <PaywallContent state={aState()} events={fakeEvents()} />
      </I18nProvider>,
    )

    expect(screen.getByRole('heading', { name: 'Seja Pro' })).toBeTruthy()
    expect(screen.getByRole('radio', { name: /Anual/ })).toBeTruthy()
  })
})

describe('paywall format', () => {
  const strings = messages.en.paywall

  it('names the store in the restore error and reads an unknown error as the unknown one', () => {
    expect(paywallErrorText({ error: 'restore_purchase_failed', storeName: 'Stripe' }, strings)).toBe(
      'No active subscription found in the Stripe.',
    )
    expect(paywallErrorText({ error: 'new_error', storeName: 'Stripe' }, strings)).toBe(
      'Something went wrong. Please try again.',
    )
  })

  it('leaves out a feature it has no strings for', () => {
    expect(featureText({ key: 'new_feature', maxFreeNotes: null }, strings)).toBeNull()
  })

  it('has no price while no plan is selected', () => {
    expect(selectedPlanPrice([{ type: 'monthly', isSelected: false, priceDescription: '$4.99', savePercentage: null }], strings)).toBeNull()
  })
})
