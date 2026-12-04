import { fireEvent, render, screen, within } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import type { BookTitles } from '@/bridge/useBookTitles'
import { I18nProvider } from '@/i18n/I18nProvider'
import { BooksContent } from './BooksContent'
import type { BooksState } from './model'
import type { OpenBook } from './openBook'
import { aBook, aGroup, aState, exodus, fakeEvents, genesis, matthew, titles } from './testData'

function renderContent(
  state: BooksState | null,
  bookTitles: BookTitles | null = titles,
  events = fakeEvents(),
  openBook: OpenBook | null = null,
) {
  const view = render(<BooksContent state={state} titles={bookTitles} events={events} openBook={openBook} />)
  return { events, ...view }
}

/** Radix opens a menu from the keyboard as from a click, and jsdom has no pointer events to click it with. */
function openMenu(name: string) {
  fireEvent.keyDown(screen.getByRole('button', { name }), { key: 'Enter' })
  return screen.getByRole('menu')
}

function sectionTitles(): string[] {
  return screen.getAllByRole('heading', { level: 2 }).map((heading) => heading.textContent)
}

function bookItem(name: string): HTMLElement {
  const item = screen.getAllByRole('listitem').find((element) => within(element).queryByText(name))
  if (!item) throw new Error(`No book ${name}`)
  return item
}

/** The book item's classes one by one, so 'first:rounded-t-xl' doesn't pass for '@books:rounded-t-xl'. */
function classesOf(name: string): string[] {
  return [...bookItem(name).classList]
}

describe('BooksContent', () => {
  describe('loading', () => {
    it('shows a loading status before the first state', () => {
      renderContent(null)

      expect(screen.getByRole('status').textContent).toBe('Loading')
      expect(screen.queryByRole('searchbox')).toBeNull()
    })

    it('waits for the group and testament titles', () => {
      renderContent(aState(), null)

      expect(screen.getByRole('status').textContent).toBe('Loading')
    })
  })

  describe('groups', () => {
    it('lists the books by group under the titles from the shared resources', () => {
      renderContent(aState())

      expect(sectionTitles()).toEqual(['Pentateuch', 'Gospels'])
      const pentateuch = screen.getByRole('region', { name: 'Pentateuch' })
      expect(within(pentateuch).getAllByRole('listitem')).toHaveLength(2)
      expect(within(screen.getByRole('region', { name: 'Gospels' })).getByText('Matthew')).toBeTruthy()
    })

    it('falls back to the group key when the titles could not be read', () => {
      renderContent(aState({ groups: [aGroup()] }), { groups: new Map(), testaments: new Map() })

      expect(sectionTitles()).toEqual(['pentateuch'])
    })

    it('shows the empty state when no group has a book', () => {
      renderContent(aState({ groups: [] }))

      expect(screen.getByText('No Books Found')).toBeTruthy()
      expect(screen.getByText('Try another search or turn off a filter.')).toBeTruthy()
    })
  })

  describe('testament', () => {
    it('marks the selected testament, titled from the shared resources', () => {
      renderContent(aState({ testament: 'new' }))

      expect(screen.getByRole('radiogroup', { name: 'Testament' })).toBeTruthy()
      expect(screen.getByRole('radio', { name: 'New Testament' }).getAttribute('aria-checked')).toBe('true')
      expect(screen.getByRole('radio', { name: 'All' }).getAttribute('aria-checked')).toBe('false')
    })

    it('selects another testament', () => {
      const { events } = renderContent(aState())

      fireEvent.click(screen.getByRole('radio', { name: 'Old Testament' }))

      expect(events.handleTestamentSelect).toHaveBeenCalledWith('old')
    })

    it('does not send an event for the testament already selected', () => {
      const { events } = renderContent(aState())

      fireEvent.click(screen.getByRole('radio', { name: 'All' }))

      expect(events.handleTestamentSelect).not.toHaveBeenCalled()
    })
  })

  describe('search, filter or sort results', () => {
    it('lists the matches flat with their count and without the testament toggle', () => {
      renderContent(aState({ showsTestamentToggle: false, filteredBooks: [genesis, matthew] }))

      expect(sectionTitles()).toEqual(['2 books'])
      expect(screen.queryByRole('radio', { name: 'All' })).toBeNull()
      expect(within(screen.getByRole('region', { name: '2 books' })).getAllByRole('listitem')).toHaveLength(2)
    })

    it('counts one book in the singular', () => {
      renderContent(aState({ showsTestamentToggle: false, filteredBooks: [genesis] }))

      expect(sectionTitles()).toEqual(['1 book'])
    })

    it('shows the empty state when nothing matches', () => {
      renderContent(aState({ showsTestamentToggle: false, filteredBooks: [] }))

      expect(screen.getByRole('status').textContent).toContain('No Books Found')
      expect(screen.queryByRole('heading', { level: 2 })).toBeNull()
    })

    it('marks the part of the name the search matched', () => {
      const { container } = renderContent(
        aState({ showsTestamentToggle: false, searchQuery: 'gen', filteredBooks: [aBook({ name: 'Gênesis' })] }),
      )

      expect(container.querySelector('mark')?.textContent).toBe('Gên')
    })
  })

  describe('search field', () => {
    it('sends what is typed', () => {
      const { events } = renderContent(aState())

      fireEvent.change(screen.getByRole('searchbox', { name: 'Search' }), { target: { value: 'ruth' } })

      expect(events.handleSearchQueryChange).toHaveBeenCalledWith('ruth')
      expect(screen.getByRole('searchbox', { name: 'Search' })).toHaveProperty('value', 'ruth')
    })

    it('starts from the query of the state', () => {
      renderContent(aState({ searchQuery: 'jo', showsTestamentToggle: false }))

      expect(screen.getByRole('searchbox', { name: 'Search' })).toHaveProperty('value', 'jo')
    })

    it('clears the search with its button, and has no button while empty', () => {
      const { events } = renderContent(aState())
      expect(screen.queryByRole('button', { name: 'Clear search' })).toBeNull()
      const field = screen.getByRole('searchbox', { name: 'Search' })
      fireEvent.change(field, { target: { value: 'ruth' } })

      fireEvent.click(screen.getByRole('button', { name: 'Clear search' }))

      expect(events.handleClearSearch).toHaveBeenCalledOnce()
      expect(field).toHaveProperty('value', '')
      expect(document.activeElement).toBe(field)
    })

    it('clears the search with Escape', () => {
      const { events } = renderContent(aState())
      const field = screen.getByRole('searchbox', { name: 'Search' })
      fireEvent.change(field, { target: { value: 'ruth' } })

      fireEvent.keyDown(field, { key: 'Escape' })

      expect(events.handleClearSearch).toHaveBeenCalledOnce()
      expect(field).toHaveProperty('value', '')
    })
  })

  describe('filter menu', () => {
    it('reports opening and lists the filters with the selected ones checked', () => {
      const { events } = renderContent(
        aState({
          filters: [
            { type: 'only_read', isSelected: true },
            { type: 'only_unread', isSelected: false },
            { type: 'favorites', isSelected: false },
          ],
        }),
      )

      const menu = openMenu('Filter')

      expect(events.handleFilterMenuOpenChange).toHaveBeenCalledWith(true)
      expect(within(menu).getByRole('menuitemcheckbox', { name: 'Read' }).getAttribute('aria-checked')).toBe('true')
      expect(within(menu).getByRole('menuitemcheckbox', { name: 'Unread' }).getAttribute('aria-checked')).toBe('false')
      expect(within(menu).getByRole('menuitemcheckbox', { name: 'Favorites' })).toBeTruthy()
    })

    it('toggles a filter', () => {
      const { events } = renderContent(aState())
      const menu = openMenu('Filter')

      fireEvent.click(within(menu).getByRole('menuitemcheckbox', { name: 'Favorites' }))

      expect(events.handleFilterToggle).toHaveBeenCalledWith('favorites')
    })

    it('reports closing', () => {
      const { events } = renderContent(aState())
      const menu = openMenu('Filter')

      fireEvent.keyDown(menu, { key: 'Escape' })

      expect(events.handleFilterMenuOpenChange).toHaveBeenLastCalledWith(false)
    })
  })

  describe('view options menu', () => {
    it('reports opening the sort options and marks the layout and sort order', () => {
      const { events } = renderContent(aState({ layout: 'grid', sortOrder: 'alphabetical_descending' }))

      const menu = openMenu('View Options')

      expect(events.handleSortMenuOpenChange).toHaveBeenCalledWith(true)
      expect(within(menu).getByRole('menuitemradio', { name: 'Grid' }).getAttribute('aria-checked')).toBe('true')
      expect(within(menu).getByRole('menuitemradio', { name: 'List' }).getAttribute('aria-checked')).toBe('false')
      expect(
        within(menu).getByRole('menuitemcheckbox', { name: 'Alphabetical (Z-A)' }).getAttribute('aria-checked'),
      ).toBe('true')
    })

    it('selects another layout', () => {
      const { events } = renderContent(aState())
      const menu = openMenu('View Options')

      fireEvent.click(within(menu).getByRole('menuitemradio', { name: 'Grid' }))

      expect(events.handleLayoutSelect).toHaveBeenCalledWith('grid')
    })

    it('does not send an event for the layout already selected', () => {
      const { events } = renderContent(aState())
      const menu = openMenu('View Options')

      fireEvent.click(within(menu).getByRole('menuitemradio', { name: 'List' }))

      expect(events.handleLayoutSelect).not.toHaveBeenCalled()
    })

    it('selects a sort order, and the selected one again to clear it', () => {
      const { events } = renderContent(aState({ sortOrder: 'alphabetical_ascending' }))
      const menu = openMenu('View Options')

      fireEvent.click(within(menu).getByRole('menuitemcheckbox', { name: 'Alphabetical (A-Z)' }))

      expect(events.handleSortOrderSelect).toHaveBeenCalledWith('alphabetical_ascending')
    })
  })

  describe('books', () => {
    it('reads each book progress as one sentence, and says when it is completed', () => {
      renderContent(aState())

      expect(within(bookItem('Genesis')).getByText('3 / 50 chapters, 6%')).toBeTruthy()
      expect(within(bookItem('Exodus')).getByText('40 / 40 chapters, 100%, Completed')).toBeTruthy()
    })

    it('presses the favorite toggle of a favorite, described by the book name', () => {
      renderContent(aState({ groups: [aGroup({ books: [aBook({ isFavorite: true }), exodus] })] }))

      const favorite = within(bookItem('Genesis')).getByRole('button', { name: 'Favorite' })
      expect(favorite.getAttribute('aria-pressed')).toBe('true')
      expect(within(bookItem('Exodus')).getByRole('button', { name: 'Favorite' }).getAttribute('aria-pressed')).toBe(
        'false',
      )
      const describedBy = favorite.getAttribute('aria-describedby') ?? ''
      expect(document.getElementById(describedBy)?.textContent).toBe('Genesis')
    })

    it('toggles a favorite by book id', () => {
      const { events } = renderContent(aState())

      fireEvent.click(within(bookItem('Exodus')).getByRole('button', { name: 'Favorite' }))

      expect(events.handleFavoriteToggle).toHaveBeenCalledWith('EXO')
    })

    it('opens a book by id from the button its name is', () => {
      const { events } = renderContent(aState({ groups: [aGroup({ books: [genesis] })] }))

      expect(within(bookItem('Genesis')).getAllByRole('button')).toHaveLength(2)
      fireEvent.click(within(bookItem('Genesis')).getByRole('button', { name: 'Genesis' }))

      expect(events.handleBookClick).toHaveBeenCalledWith('GEN')
      expect(events.handleFavoriteToggle).not.toHaveBeenCalled()
    })

    it('flows a group in two columns read one after the other, each a card of its own', () => {
      const leviticus = aBook({ id: 'LEV', name: 'Leviticus' })
      renderContent(aState({ groups: [aGroup({ books: [genesis, exodus, leviticus] })] }))

      const list = within(screen.getByRole('region', { name: 'Pentateuch' })).getByRole('list')
      // Why: jsdom applies no CSS, so the columns can only be read from the rows per column and the corner classes.
      expect(list.style.getPropertyValue('--rows')).toBe('2')
      expect(list.className).toContain('@books:grid-flow-col')
      const names = within(list)
        .getAllByRole('listitem')
        .map((item) => item.querySelector('p')?.textContent)
      expect(names).toEqual(['Genesis', 'Exodus', 'Leviticus'])
      // Why: every row rounds the list's own ends with first: and last:, so only the column split differs by row.
      expect(classesOf('Genesis')).toEqual(expect.arrayContaining(['first:rounded-t-xl', 'last:rounded-b-xl']))
      expect(classesOf('Genesis')).not.toContain('@books:rounded-b-xl')
      expect(classesOf('Exodus')).toContain('@books:rounded-b-xl')
      expect(classesOf('Exodus')).not.toContain('@books:rounded-t-xl')
      expect(classesOf('Leviticus')).toContain('@books:rounded-t-xl')
      expect(classesOf('Leviticus')).not.toContain('@books:rounded-b-xl')
    })

    it('keeps a group of one book in one card', () => {
      renderContent(aState({ groups: [aGroup({ books: [genesis] })] }))

      expect(bookItem('Genesis').className).not.toContain('@books')
    })

    it('marks the book that is open beside the books', () => {
      renderContent(aState(), titles, fakeEvents(), { bookId: 'EXO', close: vi.fn() })

      const current = screen.getAllByRole('button').filter((button) => button.getAttribute('aria-current') === 'true')
      expect(current.map((button) => button.textContent)).toEqual(['Exodus'])
    })

    it('closes the open book before opening another, so only one is on the back stack', () => {
      const calls: string[] = []
      const events = fakeEvents()
      events.handleBookClick.mockImplementation((bookId) => {
        calls.push(`open ${bookId}`)
      })
      const close = vi.fn(() => {
        calls.push('close')
      })
      renderContent(aState(), titles, events, { bookId: 'EXO', close })

      fireEvent.click(within(bookItem('Genesis')).getByRole('button', { name: 'Genesis' }))

      expect(calls).toEqual(['close', 'open GEN'])
    })

    it('does nothing when the open book is picked again', () => {
      const close = vi.fn()
      const { events } = renderContent(aState(), titles, fakeEvents(), { bookId: 'EXO', close })

      fireEvent.click(within(bookItem('Exodus')).getByRole('button', { name: 'Exodus' }))

      expect(close).not.toHaveBeenCalled()
      expect(events.handleBookClick).not.toHaveBeenCalled()
    })

    it('opens a book from its card in the grid layout', () => {
      const { events } = renderContent(aState({ layout: 'grid' }))

      fireEvent.click(within(bookItem('Exodus')).getByRole('button', { name: 'Exodus' }))

      expect(events.handleBookClick).toHaveBeenCalledWith('EXO')
    })

    it('draws the same books as cards in the grid layout', () => {
      const { events, container } = renderContent(aState({ layout: 'grid' }))

      expect(container.querySelectorAll('ul.grid > li')).toHaveLength(3)
      fireEvent.click(within(bookItem('Matthew')).getByRole('button', { name: 'Favorite' }))
      expect(events.handleFavoriteToggle).toHaveBeenCalledWith('MAT')
    })
  })

  it('shows its strings in the provider locale', () => {
    render(
      <I18nProvider locale="pt-BR">
        <BooksContent
          state={aState({ showsTestamentToggle: false, filteredBooks: [genesis] })}
          titles={titles}
          events={fakeEvents()}
          openBook={null}
        />
      </I18nProvider>,
    )

    expect(screen.getByRole('searchbox', { name: 'Pesquisar' }).getAttribute('placeholder')).toBe('Pesquisar livro...')
    expect(sectionTitles()).toEqual(['1 livro'])
    expect(screen.getByText('3 / 50 capítulos, 6%')).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Favorito' })).toBeTruthy()
  })
})
