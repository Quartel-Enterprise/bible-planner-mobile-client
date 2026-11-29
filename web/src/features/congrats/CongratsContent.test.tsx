import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import { CongratsContent, type CongratsEvents } from './CongratsContent'

function fakeEvents() {
  return {
    handleStartExploring: vi.fn<() => void>(),
    handleDismiss: vi.fn<() => void>(),
  } satisfies CongratsEvents
}

describe('CongratsContent', () => {
  it('celebrates the purchase and closes once from its button', () => {
    const events = fakeEvents()
    render(<CongratsContent events={events} />)

    expect(screen.getByRole('dialog', { name: 'Pro Unlocked' }).textContent).toContain('Thank you for upgrading!')
    fireEvent.click(screen.getByRole('button', { name: 'Start Exploring' }))
    fireEvent.keyDown(screen.getByRole('dialog'), { key: 'Escape' })

    expect(events.handleStartExploring).toHaveBeenCalledOnce()
    expect(events.handleDismiss).not.toHaveBeenCalled()
  })

  it('dismisses from Escape', () => {
    const events = fakeEvents()
    render(<CongratsContent events={events} />)

    fireEvent.keyDown(screen.getByRole('dialog'), { key: 'Escape' })

    expect(events.handleDismiss).toHaveBeenCalledOnce()
  })

  it('shows its strings in the provider locale', () => {
    render(
      <I18nProvider locale="es">
        <CongratsContent events={fakeEvents()} />
      </I18nProvider>,
    )

    expect(screen.getByRole('button', { name: 'Empezar a Explorar' })).toBeTruthy()
  })
})
