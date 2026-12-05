import { fireEvent, render, screen, within } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import { ScreenVisibilityContext } from '@/navigation/screenVisibility'
import { BookDetailsContent } from './BookDetailsContent'
import type { BookDetailsEvents, BookDetailsState } from './model'

function fakeEvents() {
  return {
    handleBack: vi.fn<() => void>(),
    handleToggleFavorite: vi.fn<() => void>(),
    handleToggleSynopsis: vi.fn<() => void>(),
    handleToggleAllChapters: vi.fn<() => void>(),
    handleUnmarkAllConfirm: vi.fn<() => void>(),
    handleUnmarkAllDismiss: vi.fn<() => void>(),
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
    isConfirmingUnmarkAll: false,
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

  describe('unmarking every chapter', () => {
    const allRead = {
      chapters: [1, 2, 3, 4].map((number) => ({ number, isRead: true })),
      areAllChaptersRead: true,
      readChaptersCount: 4,
      progress: 1,
      readPercentage: 100,
    }
    const asking = { ...allRead, isConfirmingUnmarkAll: true }

    it('leaves the question to the ViewModel, which opens it on a finished book', () => {
      const events = renderContent(aState(allRead))

      fireEvent.click(screen.getByRole('button', { name: 'Mark All as Unread' }))

      expect(events.handleToggleAllChapters).toHaveBeenCalledOnce()
      expect(events.handleUnmarkAllConfirm).not.toHaveBeenCalled()
      expect(screen.queryByRole('alertdialog')).toBeNull()
    })

    it('asks while the ViewModel is asking, naming the book and its chapters', () => {
      renderContent(aState(asking))

      const dialog = screen.getByRole('alertdialog', { name: 'Mark all as unread?' })
      expect(within(dialog).getByText('The 4 chapters of Ruth go back to unread.')).toBeTruthy()
    })

    it('reports the confirmation', () => {
      const events = renderContent(aState(asking))

      fireEvent.click(screen.getByRole('button', { name: 'Unmark' }))

      expect(events.handleUnmarkAllConfirm).toHaveBeenCalledOnce()
      expect(events.handleToggleAllChapters).not.toHaveBeenCalled()
    })

    it('reports a cancelled question as dismissed, without unmarking', () => {
      const events = renderContent(aState(asking))

      fireEvent.click(screen.getByRole('button', { name: 'Cancel' }))

      expect(events.handleUnmarkAllDismiss).toHaveBeenCalledOnce()
      expect(events.handleUnmarkAllConfirm).not.toHaveBeenCalled()
    })

    it('reports a question closed with Escape as dismissed', () => {
      const events = renderContent(aState(asking))

      fireEvent.keyDown(screen.getByRole('alertdialog'), { key: 'Escape' })

      expect(events.handleUnmarkAllDismiss).toHaveBeenCalledOnce()
      expect(events.handleUnmarkAllConfirm).not.toHaveBeenCalled()
    })

    it('stops asking once the ViewModel does', () => {
      const events = fakeEvents()
      const content = (state: BookDetailsState) => (
        <BookDetailsContent state={state} bookName="Ruth" groupTitle="History" synopsis="" events={events} />
      )
      const { rerender } = render(content(aState(asking)))

      rerender(content(aState()))

      expect(screen.queryByRole('alertdialog')).toBeNull()
      expect(events.handleUnmarkAllDismiss).not.toHaveBeenCalled()
    })

    it('reports the question as dismissed instead of showing it over a screen that covers the book', () => {
      const events = fakeEvents()
      render(
        <ScreenVisibilityContext value={false}>
          <BookDetailsContent
            state={aState(asking)}
            bookName="Ruth"
            groupTitle="History"
            synopsis=""
            events={events}
          />
        </ScreenVisibilityContext>,
      )

      expect(screen.queryByRole('alertdialog')).toBeNull()
      expect(events.handleUnmarkAllDismiss).toHaveBeenCalledOnce()
      expect(events.handleUnmarkAllConfirm).not.toHaveBeenCalled()
    })

    it('names a book of one chapter in the singular', () => {
      renderContent(aState({ ...asking, chapters: [{ number: 1, isRead: true }], totalChaptersCount: 1 }))

      expect(screen.getByText('The chapter of Ruth goes back to unread.')).toBeTruthy()
    })

    it('asks in the provider locale', () => {
      render(
        <I18nProvider locale="pt-BR">
          <BookDetailsContent
            state={aState(asking)}
            bookName="Rute"
            groupTitle="Históricos"
            synopsis=""
            events={fakeEvents()}
          />
        </I18nProvider>,
      )

      expect(screen.getByRole('button', { name: 'Marcar Todos como Não Lidos', hidden: true })).toBeTruthy()
      const dialog = screen.getByRole('alertdialog', { name: 'Marcar todos como não lidos?' })
      expect(within(dialog).getByText('Os 4 capítulos de Rute voltam a ficar como não lidos.')).toBeTruthy()
      expect(within(dialog).getByRole('button', { name: 'Desmarcar' })).toBeTruthy()
      expect(within(dialog).getByRole('button', { name: 'Cancelar' })).toBeTruthy()
    })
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
