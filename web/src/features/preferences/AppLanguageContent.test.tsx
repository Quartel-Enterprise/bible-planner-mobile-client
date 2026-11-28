import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import { AppLanguageContent } from './AppLanguageContent'
import type { AppLanguageSelection } from './model'
import { aLanguageSelection, fakeLanguageEvents } from './testData'

function renderContent(state: AppLanguageSelection | null, events = fakeLanguageEvents()) {
  render(<AppLanguageContent state={state} events={events} />)
  return events
}

describe('AppLanguageContent', () => {
  it('shows a loading status before the first state', () => {
    renderContent(null)

    expect(screen.getByRole('dialog', { name: 'App Language' })).toBeTruthy()
    expect(screen.getByRole('status').textContent).toBe('Loading')
  })

  it('lists the languages in the page language, the selected one checked', () => {
    renderContent(aLanguageSelection({ selectedLanguage: 'pt-BR' }))

    const names = screen.getAllByRole('option').map((option) => option.textContent)
    expect(names).toEqual(['English', 'Portuguese (Brazil)', 'Spanish'])
    expect(screen.getByRole('option', { name: 'Portuguese (Brazil)' }).getAttribute('aria-selected')).toBe('true')
  })

  it('selects a language once, and the ViewModel closes the sheet: no dismiss follows', () => {
    const events = renderContent(aLanguageSelection())

    fireEvent.click(screen.getByRole('option', { name: 'Spanish' }))
    fireEvent.click(screen.getByRole('option', { name: 'Portuguese (Brazil)' }))
    fireEvent.click(screen.getByRole('button', { name: 'Done' }))

    expect(events.handleLanguageSelect).toHaveBeenCalledOnce()
    expect(events.handleLanguageSelect).toHaveBeenCalledWith('es')
    expect(events.handleDismiss).not.toHaveBeenCalled()
  })

  it('moves between the languages with the arrow keys without switching or closing the sheet', () => {
    const events = renderContent(aLanguageSelection())

    fireEvent.keyDown(screen.getByRole('option', { name: 'English' }), { key: 'ArrowDown' })
    fireEvent.keyDown(screen.getByRole('option', { name: 'Portuguese (Brazil)' }), { key: 'ArrowDown' })

    expect(document.activeElement).toBe(screen.getByRole('option', { name: 'Spanish' }))
    expect(events.handleLanguageSelect).not.toHaveBeenCalled()
    expect(events.handleDismiss).not.toHaveBeenCalled()
  })

  it('ignores a language the web lacks', () => {
    renderContent(aLanguageSelection({ languages: ['en', 'fr'] }))

    expect(screen.getAllByRole('option')).toHaveLength(1)
  })

  it('keeps syncing off when logged out, asking the ViewModel to explain instead', () => {
    const events = renderContent(aLanguageSelection({ isLoggedIn: false }))

    fireEvent.click(screen.getByRole('switch', { name: 'Sync across devices' }))

    expect(events.handleSyncBlockedClick).toHaveBeenCalledOnce()
  })

  it('turns syncing off when signed in', () => {
    const events = renderContent(aLanguageSelection({ isSyncEnabled: true }))

    fireEvent.click(screen.getByRole('switch', { name: 'Sync across devices' }))

    expect(events.handleSyncToggle).toHaveBeenCalledWith(false)
  })

  it('dismisses once, from Escape or Done', () => {
    const events = renderContent(aLanguageSelection())

    fireEvent.keyDown(screen.getByRole('dialog'), { key: 'Escape' })
    fireEvent.click(screen.getByRole('button', { name: 'Done' }))

    expect(events.handleDismiss).toHaveBeenCalledOnce()
  })

  it('names the languages in the provider locale', () => {
    render(
      <I18nProvider locale="es">
        <AppLanguageContent state={aLanguageSelection()} events={fakeLanguageEvents()} />
      </I18nProvider>,
    )

    expect(screen.getByRole('dialog', { name: 'Idioma de la Aplicación' })).toBeTruthy()
    expect(screen.getByRole('option', { name: 'Español' })).toBeTruthy()
  })
})
