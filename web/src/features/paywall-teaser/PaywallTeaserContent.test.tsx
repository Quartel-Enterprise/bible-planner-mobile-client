import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import { messages } from '@/i18n/messages'
import { paywallTeaserCopy } from './format'
import { PaywallTeaserContent, type PaywallTeaserEvents } from './PaywallTeaserContent'

function fakeEvents() {
  return {
    handleSubscribe: vi.fn<() => void>(),
    handleDismiss: vi.fn<() => void>(),
  } satisfies PaywallTeaserEvents
}

describe('PaywallTeaserContent', () => {
  it('tells what Pro adds for its reason', () => {
    render(<PaywallTeaserContent reason="highlight_custom_color" events={fakeEvents()} />)

    expect(screen.getByRole('dialog', { name: 'Custom colors are Pro' })).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Use the default palette' })).toBeTruthy()
  })

  it('subscribes once, ignoring a later dismissal', () => {
    const events = fakeEvents()
    render(<PaywallTeaserContent reason="share_image_style" events={events} />)

    fireEvent.click(screen.getByRole('button', { name: 'Subscribe to Pro' }))
    fireEvent.click(screen.getByRole('button', { name: 'Use the free styles' }))

    expect(events.handleSubscribe).toHaveBeenCalledOnce()
    expect(events.handleDismiss).not.toHaveBeenCalled()
  })

  it('dismisses from Escape', () => {
    const events = fakeEvents()
    render(<PaywallTeaserContent reason="chapter_study_limit" events={events} />)

    fireEvent.keyDown(screen.getByRole('dialog'), { key: 'Escape' })

    expect(events.handleDismiss).toHaveBeenCalledOnce()
  })

  it('shows its strings in the provider locale', () => {
    render(
      <I18nProvider locale="pt-BR">
        <PaywallTeaserContent reason="chapter_listening_pro_only" events={fakeEvents()} />
      </I18nProvider>,
    )

    expect(screen.getByRole('dialog', { name: 'Ouça com o Pro' })).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Assinar o Pro' })).toBeTruthy()
  })
})

describe('paywallTeaserCopy', () => {
  it('falls back to the chapter study copy for a reason Kotlin adds later', () => {
    const strings = messages.en.paywallTeaser

    expect(paywallTeaserCopy('new_reason', strings)).toBe(strings.reasons.chapter_study_limit)
  })
})
