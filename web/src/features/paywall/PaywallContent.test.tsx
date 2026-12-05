import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import { ScreenIdContext, ScreenLabels, ScreenLabelsContext, ScreenPathContext } from '@/navigation/screenPath'
import { messages } from '@/i18n/messages'
import { featureText, paywallErrorText, selectedPlanText } from './format'
import type { PaywallEvents, PaywallState } from './model'
import { PaywallContent } from './PaywallContent'

function fakeEvents() {
  return {
    handlePlanSelect: vi.fn<(type: string) => void>(),
    handleSubscribe: vi.fn<() => void>(),
    handleRestore: vi.fn<() => void>(),
    handleRetry: vi.fn<() => void>(),
    handleLegalLinkClick: vi.fn<(link: 'terms_of_service' | 'privacy_policy') => void>(),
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
    expect(screen.getByText(/Secure payment via Stripe\. Cancel anytime\./)).toBeTruthy()
  })

  it('says that the selected plan renews at its price until cancelled, before where the payment goes', () => {
    const { rerender } = render(<PaywallContent state={aState()} events={fakeEvents()} />)
    expect(
      screen.getByText('Renews automatically at $29.99 per year until you cancel. Secure payment via Stripe. Cancel anytime.'),
    ).toBeTruthy()

    const monthly = aState({
      plans: [
        { type: 'annual', isSelected: false, priceDescription: '$29.99', savePercentage: 50 },
        { type: 'monthly', isSelected: true, priceDescription: '$4.99', savePercentage: null },
      ],
    })
    rerender(<PaywallContent state={monthly} events={fakeEvents()} />)
    expect(screen.getByText(/Renews automatically at \$4\.99 per month until you cancel\./)).toBeTruthy()
  })

  it('links the terms of service and the privacy policy in a new tab, and leaves them out without their addresses', () => {
    const links = { termsOfServiceUrl: 'https://example.test/terms', privacyPolicyUrl: 'https://example.test/privacy' }
    const { rerender } = render(<PaywallContent state={aState()} events={fakeEvents()} links={links} />)

    const terms = screen.getByRole('link', { name: /^Terms of Service/ })
    const privacy = screen.getByRole('link', { name: /^Privacy Policy/ })
    expect([terms.getAttribute('href'), terms.getAttribute('target')]).toEqual(['https://example.test/terms', '_blank'])
    expect(privacy.getAttribute('href')).toBe('https://example.test/privacy')

    rerender(<PaywallContent state={aState()} events={fakeEvents()} />)
    expect(screen.queryByRole('link', { name: /^Terms of Service/ })).toBeNull()
  })

  it('hands a click on a legal link to the ViewModel, by its key, instead of following it', () => {
    const links = { termsOfServiceUrl: 'https://example.test/terms', privacyPolicyUrl: 'https://example.test/privacy' }
    const events = fakeEvents()
    render(<PaywallContent state={aState()} events={events} links={links} />)

    const isFollowed = fireEvent.click(screen.getByRole('link', { name: /^Terms of Service/ }))
    fireEvent.click(screen.getByRole('link', { name: /^Privacy Policy/ }))

    expect(isFollowed).toBe(false)
    expect(events.handleLegalLinkClick.mock.calls).toEqual([['terms_of_service'], ['privacy_policy']])
  })

  it('leaves a click with a modifier key on a legal link to the browser', () => {
    const links = { termsOfServiceUrl: 'https://example.test/terms', privacyPolicyUrl: 'https://example.test/privacy' }
    const events = fakeEvents()
    render(<PaywallContent state={aState()} events={events} links={links} />)
    const terms = screen.getByRole('link', { name: /^Terms of Service/ })
    // Why: jsdom can't follow a link; the test only needs to know the click was left alone.
    terms.addEventListener('click', (event) => {
      expect(event.defaultPrevented).toBe(false)
      event.preventDefault()
    })

    fireEvent.click(terms, { metaKey: true })

    expect(events.handleLegalLinkClick).not.toHaveBeenCalled()
  })

  it('says where to finish the payment while the checkout it opened is awaited, not during a restore', () => {
    const now = vi.spyOn(performance, 'now').mockReturnValue(0)
    const events = fakeEvents()
    const { rerender } = render(<PaywallContent state={aState()} events={events} />)
    expect(screen.queryByText(/Finish the payment/)).toBeNull()

    fireEvent.click(screen.getByRole('button', { name: /Subscribe/ }))
    rerender(<PaywallContent state={aState({ isPurchasing: true })} events={events} />)
    expect(screen.getByText(/Finish the payment/).closest('[role="status"]')?.textContent).toBe(
      'Finish the payment in the tab that opened in your browser. Pro unlocks here on its own.',
    )

    rerender(<PaywallContent state={aState()} events={events} />)
    expect(screen.queryByText(/Finish the payment/)).toBeNull()
    now.mockReturnValue(5000)
    fireEvent.click(screen.getByRole('button', { name: 'Restore your purchase.' }))
    rerender(<PaywallContent state={aState({ isPurchasing: true })} events={events} />)
    expect(screen.queryByText(/Finish the payment/)).toBeNull()
    now.mockRestore()
  })

  it('goes by the first of two quick clicks, the one the ViewModel takes', () => {
    const now = vi.spyOn(performance, 'now').mockReturnValue(0)
    const events = fakeEvents()
    const { rerender } = render(<PaywallContent state={aState()} events={events} />)

    fireEvent.click(screen.getByRole('button', { name: 'Restore your purchase.' }))
    now.mockReturnValue(200)
    fireEvent.click(screen.getByRole('button', { name: /Subscribe/ }))
    rerender(<PaywallContent state={aState({ isPurchasing: true })} events={events} />)

    expect(screen.queryByText(/Finish the payment/)).toBeNull()
    now.mockRestore()
  })

  it('goes by the next click right after a purchase that failed fast', () => {
    const now = vi.spyOn(performance, 'now').mockReturnValue(0)
    const events = fakeEvents()
    const { rerender } = render(<PaywallContent state={aState()} events={events} />)

    fireEvent.click(screen.getByRole('button', { name: /Subscribe/ }))
    rerender(<PaywallContent state={aState({ isPurchasing: true })} events={events} />)
    rerender(<PaywallContent state={aState()} events={events} />)
    now.mockReturnValue(300)
    fireEvent.click(screen.getByRole('button', { name: 'Restore your purchase.' }))
    rerender(<PaywallContent state={aState({ isPurchasing: true })} events={events} />)

    expect(screen.queryByText(/Finish the payment/)).toBeNull()
    now.mockRestore()
  })

  it('turns the actions off while a purchase runs', () => {
    render(<PaywallContent state={aState({ isPurchasing: true })} events={fakeEvents()} />)

    const busy = screen.getAllByRole<HTMLButtonElement>('button').find((button) => button.getAttribute('aria-busy') === 'true')
    expect(busy?.disabled).toBe(true)
    expect(screen.getByRole<HTMLButtonElement>('button', { name: 'Restore your purchase.' }).disabled).toBe(true)
  })

  it('tells when the plans did not load and asks the ViewModel to load them again, offering no plan', () => {
    const events = fakeEvents()
    render(<PaywallContent state={aState({ status: 'error', plans: [], features: [] })} events={events} />)

    expect(screen.getByRole('alert').textContent).toBe('Unable to load subscription options.Try again')
    expect(screen.queryByRole('radio')).toBeNull()
    fireEvent.click(screen.getByRole('button', { name: 'Try again' }))

    expect(events.handleRetry).toHaveBeenCalledOnce()
  })

  it("takes the focus to the plans' heading on a retry, whose button the loading plans take away", () => {
    render(<PaywallContent state={aState({ status: 'error', plans: [], features: [] })} events={fakeEvents()} />)
    expect(document.activeElement).toBe(document.body)

    fireEvent.click(screen.getByRole('button', { name: 'Try again' }))

    expect(document.activeElement).toBe(screen.getByRole('heading', { name: 'Choose your plan' }))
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
    expect(selectedPlanText([{ type: 'monthly', isSelected: false, priceDescription: '$4.99', savePercentage: null }], strings)).toBeNull()
  })
})
