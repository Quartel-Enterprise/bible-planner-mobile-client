import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import { StudySuggestionContent } from './StudySuggestionContent'
import { studySuggestionMessageText } from './format'
import { messages } from '@/i18n/messages'
import type { StudySuggestionEvents, StudySuggestionState } from './model'

function fakeEvents() {
  return {
    handleToggle: vi.fn<(isNewValueOn: boolean) => void>(),
    handleModeClick: vi.fn<(mode: string) => void>(),
    handleSyncToggle: vi.fn<(isOn: boolean) => void>(),
    handleSyncBlockedClick: vi.fn<() => void>(),
    handleDismiss: vi.fn<() => void>(),
  } satisfies StudySuggestionEvents
}

function aState(overrides: Partial<StudySuggestionState> = {}): StudySuggestionState {
  return {
    settings: { isEnabled: true, mode: 'dialog' },
    modes: ['dialog', 'banner'],
    isSyncEnabled: false,
    isLoggedIn: true,
    ...overrides,
  }
}

describe('StudySuggestionContent', () => {
  it('shows a loading status until the settings load', () => {
    render(<StudySuggestionContent state={aState({ settings: null })} events={fakeEvents()} />)

    expect(screen.getByRole('status').textContent).toBe('Loading')
    expect(screen.queryByRole('switch', { name: 'Show the suggestion' })).toBeNull()
  })

  it('turns the suggestion off, describing what it does now', () => {
    const events = fakeEvents()
    render(<StudySuggestionContent state={aState()} events={events} />)

    const toggle = screen.getByRole('switch', { name: 'Show the suggestion' })
    expect(toggle.getAttribute('aria-describedby')).toBeTruthy()
    expect(screen.getByText("When you finish the day's last chapter")).toBeTruthy()
    fireEvent.click(toggle)

    expect(events.handleToggle.mock.calls).toEqual([[false]])
  })

  it('sends each mode tap, an arrow key choosing the mode it moves to', () => {
    const events = fakeEvents()
    render(<StudySuggestionContent state={aState()} events={events} />)

    fireEvent.click(screen.getByRole('radio', { name: /Discreet banner/ }))
    // Why: Radix clicks the radio an arrow key moves the focus to while the key is down.
    const dialog = screen.getByRole('radio', { name: /Prominent notice/ })
    fireEvent.keyDown(dialog, { key: 'ArrowUp' })
    fireEvent.click(dialog)
    fireEvent.keyUp(dialog, { key: 'ArrowUp' })

    expect(events.handleModeClick.mock.calls).toEqual([['banner'], ['dialog']])
  })

  it('only moves the focus with the arrow keys while the suggestion is off, explaining nothing', () => {
    const events = fakeEvents()
    render(<StudySuggestionContent state={aState({ settings: { isEnabled: false, mode: 'dialog' } })} events={events} />)

    const banner = screen.getByRole('radio', { name: /Discreet banner/ })
    fireEvent.keyDown(banner, { key: 'ArrowDown' })
    fireEvent.click(banner)
    fireEvent.keyUp(banner, { key: 'ArrowDown' })
    fireEvent.click(banner)

    expect(events.handleModeClick.mock.calls).toEqual([['banner']])
  })

  it('sends a tap on any mode while the suggestion is off, so the ViewModel explains why', () => {
    const events = fakeEvents()
    render(<StudySuggestionContent state={aState({ settings: { isEnabled: false, mode: 'dialog' } })} events={events} />)

    expect(screen.getByText("You won't see the suggestion")).toBeTruthy()
    fireEvent.click(screen.getByRole('radio', { name: /Prominent notice/ }))
    fireEvent.click(screen.getByRole('radio', { name: /Discreet banner/ }))

    expect(events.handleModeClick.mock.calls).toEqual([['dialog'], ['banner']])
  })

  it('keeps the sync switch off logged out and asks the ViewModel why on a click', () => {
    const events = fakeEvents()
    render(<StudySuggestionContent state={aState({ isSyncEnabled: true, isLoggedIn: false })} events={events} />)

    const sync = screen.getByRole('switch', { name: 'Sync across devices' })
    expect(sync.getAttribute('aria-checked')).toBe('false')
    fireEvent.click(sync)

    expect(events.handleSyncBlockedClick).toHaveBeenCalledOnce()
    expect(events.handleSyncToggle).not.toHaveBeenCalled()
  })

  it('dismisses once from Done', () => {
    const events = fakeEvents()
    render(<StudySuggestionContent state={aState()} events={events} />)

    fireEvent.click(screen.getByRole('button', { name: 'Done' }))
    fireEvent.click(screen.getByRole('button', { name: 'Done' }))

    expect(events.handleDismiss).toHaveBeenCalledOnce()
  })

  it('shows its strings in the provider locale', () => {
    render(
      <I18nProvider locale="pt-BR">
        <StudySuggestionContent state={aState()} events={fakeEvents()} />
      </I18nProvider>,
    )

    expect(screen.getByRole('dialog', { name: 'Sugestão de estudo' })).toBeTruthy()
    expect(screen.getByRole('button', { name: 'OK' })).toBeTruthy()
  })
})

describe('studySuggestionMessageText', () => {
  it('words the known messages and leaves out an unknown one', () => {
    const strings = messages.en.studySuggestion

    expect(studySuggestionMessageText('mode_blocked', strings)).toBe('Enable the suggestion to choose how it appears')
    expect(studySuggestionMessageText('celebrate', strings)).toBeNull()
  })
})
