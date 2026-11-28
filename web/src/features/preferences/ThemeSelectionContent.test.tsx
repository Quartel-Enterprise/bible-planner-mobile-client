import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import { ScreenVisibilityContext } from '@/navigation/screenVisibility'
import type { ThemeSelection } from './model'
import { aThemeSelection, fakeThemeEvents } from './testData'
import { ThemeSelectionContent } from './ThemeSelectionContent'

function renderContent(state: ThemeSelection | null, events = fakeThemeEvents()) {
  render(<ThemeSelectionContent state={state} events={events} />)
  return events
}

describe('ThemeSelectionContent', () => {
  it('shows a loading status until the stored theme loads', () => {
    renderContent(null)

    expect(screen.getByRole('dialog', { name: 'Theme' })).toBeTruthy()
    expect(screen.getByRole('status').textContent).toBe('Loading')
  })

  it('marks the active theme and selects another', () => {
    const events = renderContent(aThemeSelection())

    expect(screen.getByRole('option', { name: 'Dark' }).getAttribute('aria-selected')).toBe('true')
    fireEvent.click(screen.getByRole('option', { name: 'Light' }))
    fireEvent.click(screen.getByRole('option', { name: 'Dark' }))

    expect(events.handleThemeSelect).toHaveBeenCalledOnce()
    expect(events.handleThemeSelect).toHaveBeenCalledWith('light')
  })

  it('selects the contrast', () => {
    const events = renderContent(aThemeSelection({ selectedContrast: 'standard' }))

    fireEvent.click(screen.getByRole('radio', { name: 'High' }))

    expect(events.handleContrastSelect).toHaveBeenCalledWith('high')
  })

  it('leaves dynamic colors out where the platform has none', () => {
    renderContent(aThemeSelection({ isDynamicColorsOn: null }))

    expect(screen.queryByRole('switch', { name: 'Dynamic colors' })).toBeNull()
    expect(screen.getByRole('radiogroup', { name: 'Contrast' })).toBeTruthy()
  })

  it('offers dynamic colors where the shared state does, hiding the contrast while they are on', () => {
    const events = renderContent(aThemeSelection({ isDynamicColorsOn: true }))

    fireEvent.click(screen.getByRole('switch', { name: 'Dynamic colors' }))
    fireEvent.click(screen.getByRole('button', { name: 'Information' }))

    expect(events.handleDynamicColorsToggle).toHaveBeenCalledWith(false)
    expect(events.handleDynamicColorsInfoClick).toHaveBeenCalledOnce()
    expect(screen.queryByRole('radiogroup', { name: 'Contrast' })).toBeNull()
  })

  it('turns syncing on when signed in', () => {
    const events = renderContent(aThemeSelection({ isLoggedIn: true, isSyncEnabled: false }))

    const toggle = screen.getByRole('switch', { name: 'Sync across devices' })
    expect(toggle.getAttribute('aria-describedby')).toBeTruthy()
    fireEvent.click(toggle)

    expect(events.handleSyncToggle).toHaveBeenCalledWith(true)
    expect(events.handleSyncBlockedClick).not.toHaveBeenCalled()
  })

  it('keeps syncing off when logged out, asking the ViewModel to explain instead', () => {
    const events = renderContent(aThemeSelection({ isLoggedIn: false, isSyncEnabled: true }))

    const toggle = screen.getByRole('switch', { name: 'Sync across devices' })
    expect(toggle.getAttribute('aria-checked')).toBe('false')
    fireEvent.click(toggle)

    expect(events.handleSyncBlockedClick).toHaveBeenCalledOnce()
    expect(events.handleSyncToggle).not.toHaveBeenCalled()
  })

  it('dismisses once, from Done or Escape', () => {
    const events = renderContent(aThemeSelection())

    fireEvent.click(screen.getByRole('button', { name: 'Done' }))
    fireEvent.keyDown(screen.getByRole('dialog'), { key: 'Escape' })

    expect(events.handleDismiss).toHaveBeenCalledOnce()
  })

  it('closes, without dismissing, while a screen it opened covers it', () => {
    const events = fakeThemeEvents()
    render(
      <ScreenVisibilityContext value={false}>
        <ThemeSelectionContent state={aThemeSelection()} events={events} />
      </ScreenVisibilityContext>,
    )

    expect(screen.queryByRole('dialog')).toBeNull()
    expect(events.handleDismiss).not.toHaveBeenCalled()
  })

  it('shows its strings in the provider locale', () => {
    render(
      <I18nProvider locale="pt-BR">
        <ThemeSelectionContent state={aThemeSelection()} events={fakeThemeEvents()} />
      </I18nProvider>,
    )

    expect(screen.getByRole('dialog', { name: 'Tema' })).toBeTruthy()
    expect(screen.getByRole('option', { name: 'Escuro' })).toBeTruthy()
  })
})
