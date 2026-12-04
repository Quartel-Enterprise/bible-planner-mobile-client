import { fireEvent, render, screen, within } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import { BookDetailsContent } from './BookDetailsContent'
import type { BookDetailsEvents, BookDetailsState } from './model'

function fakeEvents() {
  return {
    handleBack: vi.fn<() => void>(),
    handleToggleFavorite: vi.fn<() => void>(),
    handleToggleSynopsis: vi.fn<() => void>(),
    handleToggleAllChapters: vi.fn<() => void>(),
    handleChapterClick: vi.fn<(chapterNumber: number) => void>(),
  } satisfies BookDetailsEvents
}

function aState(overrides: Partial<BookDetailsState> = {}): BookDetailsState {
  return {
    bookId: 'RUT',
    groupKey: 'history',
    chapters: [
      { number: 1, isRead: true },
      { number: 2, isRead: false },
      { number: 3, isRead: false },
      { number: 4, isRead: false },
    ],
    progress: 0.25,
    readPercentage: 25,
    readChaptersCount: 1,
    totalChaptersCount: 4,
    areAllChaptersRead: false,
    isFavorite: false,
    isSynopsisExpanded: false,
    ...overrides,
  }
}

function renderContent(state: BookDetailsState | null, events = fakeEvents()) {
  render(
    <BookDetailsContent
      state={state}
      bookName="Ruth"
      groupTitle="History"
      synopsis="Ruth stays with Naomi."
      events={events}
    />,
  )
  return events
}

describe('BookDetailsContent', () => {
  it('shows a loading status until the book loads, with a way back', () => {
    const events = renderContent(null)

    expect(screen.getByRole('status').textContent).toBe('Loading')
    expect(screen.queryByRole('button', { name: 'Favorite' })).toBeNull()
    fireEvent.click(screen.getByRole('button', { name: 'Back' }))
    expect(events.handleBack).toHaveBeenCalledOnce()
  })

  it('shows the book, its progress, synopsis and group', () => {
    renderContent(aState())

    expect(screen.getByRole('heading', { level: 1, name: 'Ruth' })).toBeTruthy()
    const progress = screen.getByRole('region', { name: 'Reading Progress' })
    expect(progress.textContent).toContain('1 / 4 read')
    expect(progress.textContent).toContain('25%')
    const synopsis = screen.getByRole('region', { name: 'Synopsis' })
    expect(synopsis.textContent).toContain('Ruth stays with Naomi.')
    expect(synopsis.textContent).toContain('History')
  })

  it('goes back once, however often it is clicked', () => {
    const events = renderContent(aState())

    fireEvent.click(screen.getByRole('button', { name: 'Back' }))
    fireEvent.click(screen.getByRole('button', { name: 'Back' }))

    expect(events.handleBack).toHaveBeenCalledOnce()
  })

  it('closes from the panel button as from the bar, once between the two', () => {
    const events = renderContent(aState())

    fireEvent.click(screen.getByRole('button', { name: 'Close' }))
    fireEvent.click(screen.getByRole('button', { name: 'Back' }))

    expect(events.handleBack).toHaveBeenCalledOnce()
  })

  it('shows the way back on a phone or a tablet and the close button on the desktop', () => {
    renderContent(aState())

    // Why: jsdom applies no CSS, so which button a width shows can only be read from its breakpoint classes.
    expect(screen.getByRole('button', { name: 'Back' }).className.split(' ')).toContain('lg:hidden')
    expect(screen.getByRole('button', { name: 'Close' }).className.split(' ')).toContain('max-lg:hidden')
  })

  it('toggles the favorite, showing whether it is one', () => {
    const events = renderContent(aState({ isFavorite: true }))

    const favorite = screen.getByRole('button', { name: 'Favorite' })
    expect(favorite.getAttribute('aria-pressed')).toBe('true')
    fireEvent.click(favorite)

    expect(events.handleToggleFavorite).toHaveBeenCalledOnce()
  })

  it('expands and collapses the synopsis', () => {
    const events = renderContent(aState())

    const toggle = screen.getByRole('button', { name: 'Show More' })
    expect(toggle.getAttribute('aria-expanded')).toBe('false')
    fireEvent.click(toggle)

    expect(events.handleToggleSynopsis).toHaveBeenCalledOnce()
  })

  it('offers to collapse an expanded synopsis', () => {
    renderContent(aState({ isSynopsisExpanded: true }))

    expect(screen.getByRole('button', { name: 'Show Less' }).getAttribute('aria-expanded')).toBe('true')
  })

  it('opens a chapter, telling read ones apart', () => {
    const events = renderContent(aState())

    const chapters = screen.getByRole('region', { name: 'Chapters' })
    expect(within(chapters).getByRole('button', { name: '1, Read' })).toBeTruthy()
    fireEvent.click(within(chapters).getByRole('button', { name: '2, Unread' }))

    expect(events.handleChapterClick).toHaveBeenCalledWith(2)
  })

  it('marks every chapter as read', () => {
    const events = renderContent(aState())

    fireEvent.click(screen.getByRole('button', { name: 'Mark All as Read' }))

    expect(events.handleToggleAllChapters).toHaveBeenCalledOnce()
  })

  it('offers to mark all as unread once every chapter is read', () => {
    renderContent(aState({ areAllChaptersRead: true, readChaptersCount: 4, progress: 1, readPercentage: 100 }))

    expect(screen.getByRole('button', { name: 'Mark All as Unread' })).toBeTruthy()
    expect(screen.getByRole('region', { name: 'Reading Progress' }).textContent).toContain('100%')
  })

  it("shows the ViewModel's percentage rather than working out its own", () => {
    renderContent(aState({ readChaptersCount: 1, totalChaptersCount: 3, progress: 1 / 3, readPercentage: 33 }))

    expect(screen.getByRole('region', { name: 'Reading Progress' }).textContent).toContain('33%')
  })

  it('shows its strings in the provider locale', () => {
    render(
      <I18nProvider locale="pt-BR">
        <BookDetailsContent state={aState()} bookName="Rute" groupTitle="" synopsis={null} events={fakeEvents()} />
      </I18nProvider>,
    )

    expect(screen.getByRole('button', { name: 'Marcar Todos como Lidos' })).toBeTruthy()
    expect(screen.getByRole('region', { name: 'Progresso de Leitura' }).textContent).toContain('1 / 4 lidos')
  })
})
