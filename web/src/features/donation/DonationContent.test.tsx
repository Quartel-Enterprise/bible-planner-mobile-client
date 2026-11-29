import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import { DonationContent } from './DonationContent'
import type { DonationEvents, DonationState } from './model'

function fakeEvents() {
  return {
    handleCopy: vi.fn<(type: string) => void>(),
    handleToggleBitcoin: vi.fn<() => void>(),
    handleToggleUsdt: vi.fn<() => void>(),
    handleTogglePix: vi.fn<() => void>(),
    handleOpenPixQr: vi.fn<() => void>(),
    handleOpenGitHubSponsors: vi.fn<() => void>(),
    handleDismiss: vi.fn<() => void>(),
  } satisfies DonationEvents
}

function aState(overrides: Partial<DonationState> = {}): DonationState {
  return {
    isBitcoinExpanded: false,
    isUsdtExpanded: false,
    isPixExpanded: false,
    copiedType: null,
    sections: ['bitcoin', 'usdt', 'pix', 'github'],
    addresses: [
      { type: 'btc_onchain', address: 'bc1-address' },
      { type: 'btc_lightning', address: 'lnurl-address' },
      { type: 'usdt_erc20', address: '0x-address' },
      { type: 'usdt_trc20', address: 'T-address' },
      { type: 'pix', address: 'pix-key' },
    ],
    ...overrides,
  }
}

function renderContent(state: DonationState | null, events = fakeEvents()) {
  render(<DonationContent state={state} events={events} />)
  return events
}

describe('DonationContent', () => {
  it('shows a loading status until the sheet’s state arrives', () => {
    renderContent(null)

    expect(screen.getByRole('dialog', { name: 'Support this project' })).toBeTruthy()
    expect(screen.getByRole('status').textContent).toBe('Loading')
  })

  it('lists the ways to give in the given order, collapsed', () => {
    renderContent(aState({ sections: ['pix', 'bitcoin', 'usdt', 'github', 'later'] }))

    const toggles = screen.getAllByRole('button', { expanded: false })
    expect(toggles.map((toggle) => toggle.textContent)).toEqual([
      'Brazilian PixRandom Key & QR Code',
      'BitcoinOn-chain & Lightning',
      'USDTERC20 / TRC20',
    ])
    expect(screen.queryByText('bc1-address')).toBeNull()
  })

  it('toggles each section', () => {
    const events = renderContent(aState())

    fireEvent.click(screen.getByRole('button', { name: /Bitcoin/ }))
    fireEvent.click(screen.getByRole('button', { name: /USDT/ }))
    fireEvent.click(screen.getByRole('button', { name: /Brazilian Pix/ }))

    expect(events.handleToggleBitcoin).toHaveBeenCalledOnce()
    expect(events.handleToggleUsdt).toHaveBeenCalledOnce()
    expect(events.handleTogglePix).toHaveBeenCalledOnce()
  })

  it('copies an expanded section’s addresses, showing the one copied', () => {
    const events = renderContent(aState({ isBitcoinExpanded: true, copiedType: 'btc_lightning' }))

    expect(screen.getByRole('button', { name: /Bitcoin/, expanded: true })).toBeTruthy()
    expect(screen.getByRole('button', { name: /^On-chain\s*bc1-address/ })).toBeTruthy()
    expect(screen.getByRole('button', { name: /^Lightning Network\s*Address copied/ })).toBeTruthy()
    fireEvent.click(screen.getByRole('button', { name: /^On-chain\s*bc1-address/ }))

    expect(events.handleCopy).toHaveBeenCalledWith('btc_onchain')
  })

  it('copies the PIX key and opens its QR code', () => {
    const events = renderContent(aState({ isPixExpanded: true }))

    fireEvent.click(screen.getByRole('button', { name: /^Random Key\s*pix-key/ }))
    fireEvent.click(screen.getByRole('button', { name: 'QR Code' }))

    expect(events.handleCopy).toHaveBeenCalledWith('pix')
    expect(events.handleOpenPixQr).toHaveBeenCalledOnce()
  })

  it('opens GitHub Sponsors', () => {
    const events = renderContent(aState())

    fireEvent.click(screen.getByRole('button', { name: /GitHub Sponsors/ }))

    expect(events.handleOpenGitHubSponsors).toHaveBeenCalledOnce()
  })

  it('dismisses once, from Maybe later, Close or Escape', () => {
    const events = renderContent(aState())

    fireEvent.click(screen.getByRole('button', { name: 'Maybe later' }))
    fireEvent.click(screen.getByRole('button', { name: 'Close' }))
    fireEvent.keyDown(screen.getByRole('dialog'), { key: 'Escape' })

    expect(events.handleDismiss).toHaveBeenCalledOnce()
  })

  it('shows its strings in the provider locale', () => {
    render(
      <I18nProvider locale="pt-BR">
        <DonationContent state={aState()} events={fakeEvents()} />
      </I18nProvider>,
    )

    expect(screen.getByRole('dialog', { name: 'Apoie este projeto' })).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Talvez mais tarde' })).toBeTruthy()
  })
})
