import { fireEvent, render, screen, within } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import { ScreenIdContext, ScreenLabels, ScreenLabelsContext } from '@/navigation/screenPath'
import { ReleaseNotesContent } from './ReleaseNotesContent'
import type { ReleaseNote, ReleaseNotesEvents, ReleaseNotesState } from './model'

function fakeEvents() {
  return {
    handleTabSelected: vi.fn<(tab: string) => void>(),
    handleBackClick: vi.fn<() => void>(),
    handleAllReleasesClick: vi.fn<() => void>(),
    handleVersionClick: vi.fn<(version: string) => void>(),
  } satisfies ReleaseNotesEvents
}

function aNote(overrides: Partial<ReleaseNote> = {}): ReleaseNote {
  return {
    version: '3.2.0',
    changes: ['Release notes on the web', 'Faster reader'],
    type: 'latest',
    isClickable: true,
    date: { kind: 'days_ago', count: 3, date: null },
    ...overrides,
  }
}

function aState(overrides: Partial<ReleaseNotesState> = {}): ReleaseNotesState {
  return {
    status: 'success',
    tabs: ['past_versions', 'latest', 'upcoming'],
    currentTab: 'latest',
    notes: [aNote()],
    ...overrides,
  }
}

describe('ReleaseNotesContent', () => {
  it('shows a loading status until the notes load', () => {
    render(<ReleaseNotesContent state={aState({ status: 'loading', tabs: [], notes: [] })} events={fakeEvents()} />)

    expect(screen.getByRole('status').textContent).toBe('Loading')
  })

  it('explains when the notes fail to load', () => {
    render(<ReleaseNotesContent state={aState({ status: 'error', tabs: [], notes: [] })} events={fakeEvents()} />)

    expect(screen.getByText('Failed to load release notes. Please try again later.')).toBeTruthy()
  })

  it("shows the current tab's versions with their date, tag and changes", () => {
    render(<ReleaseNotesContent state={aState()} events={fakeEvents()} />)

    expect(screen.getByRole('heading', { level: 2 }).textContent).toBe('3.2.0')
    expect(screen.getByText('3 days ago')).toBeTruthy()
    expect(screen.getByText('LATEST')).toBeTruthy()
    expect(within(screen.getByRole('main')).getAllByRole('listitem').map((item) => item.textContent)).toEqual([
      '•Release notes on the web',
      '•Faster reader',
    ])
  })

  it('switches to another tab, but not to the selected one', () => {
    const events = fakeEvents()
    render(<ReleaseNotesContent state={aState()} events={events} />)

    fireEvent.click(screen.getByRole('radio', { name: 'Latest Update' }))
    fireEvent.click(screen.getByRole('radio', { name: 'Future Versions' }))

    expect(events.handleTabSelected.mock.calls).toEqual([['upcoming']])
  })

  it('hides the tabs when there is only one', () => {
    render(<ReleaseNotesContent state={aState({ tabs: ['latest'] })} events={fakeEvents()} />)

    expect(screen.queryByRole('radio')).toBeNull()
  })

  it('opens a released version on GitHub, but not an upcoming one', () => {
    const events = fakeEvents()
    const upcoming = aNote({ version: '3.3.0', type: 'upcoming', isClickable: false, date: null })
    render(<ReleaseNotesContent state={aState({ notes: [aNote(), upcoming] })} events={events} />)

    fireEvent.click(screen.getByRole('button', { name: /3\.2\.0/ }))

    expect(events.handleVersionClick.mock.calls).toEqual([['3.2.0']])
    expect(screen.queryByRole('button', { name: /3\.3\.0/ })).toBeNull()
    expect(screen.getByText('NOT AVAILABLE YET')).toBeTruthy()
  })

  it('opens every release on GitHub from the header', () => {
    const events = fakeEvents()
    render(<ReleaseNotesContent state={aState()} events={events} />)

    fireEvent.click(screen.getByRole('button', { name: 'Open on GitHub' }))

    expect(events.handleAllReleasesClick).toHaveBeenCalledOnce()
  })

  it('goes back once through its own event, even when asked again before the stack pops', () => {
    const events = fakeEvents()
    const labels = new ScreenLabels()
    render(
      <ScreenLabelsContext value={labels}>
        <ScreenIdContext value="release_notes">
          <ReleaseNotesContent state={null} events={events} />
        </ScreenIdContext>
      </ScreenLabelsContext>,
    )

    labels.back('release_notes')?.()
    labels.back('release_notes')?.()

    expect(labels.snapshot().get('release_notes')).toBe('Release Notes')
    expect(events.handleBackClick).toHaveBeenCalledOnce()
  })

  it('shows its strings in the provider locale', () => {
    render(
      <I18nProvider locale="pt-BR">
        <ReleaseNotesContent state={aState()} events={fakeEvents()} />
      </I18nProvider>,
    )

    expect(screen.getByRole('heading', { level: 1 }).textContent).toBe('Notas de Atualização')
    expect(screen.getByText('3 dias atrás')).toBeTruthy()
  })
})
