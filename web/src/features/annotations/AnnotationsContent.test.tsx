import { fireEvent, render, screen, within } from '@testing-library/react'
import { describe, expect, it } from 'vitest'

import { ScreenIdContext, ScreenLabels, ScreenLabelsContext } from '@/navigation/screenPath'
import { ScreenVisibilityContext } from '@/navigation/screenVisibility'
import { AnnotationsContent } from './AnnotationsContent'
import type { AnnotationsState } from './model'
import { aContent, aState, bookNames, fakeEvents, highlighted, noted, yellow } from './testData'

function renderContent(state: AnnotationsState | null, events = fakeEvents(), isTop = true) {
  const tree = (next: AnnotationsState | null, top: boolean) => (
    <ScreenVisibilityContext value={top}>
      <AnnotationsContent state={next} bookNames={bookNames} events={events} />
    </ScreenVisibilityContext>
  )
  const view = render(tree(state, isTop))
  const rerender = (next: AnnotationsState | null, top = true) => {
    view.rerender(tree(next, top))
  }
  return { events, ...view, rerender }
}

/** Radix opens a menu from the keyboard as from a click, and jsdom has no pointer events to click it with. */
function openMenu(name: string | RegExp) {
  fireEvent.keyDown(screen.getByRole('button', { name }), { key: 'Enter' })
  return screen.getByRole('menu')
}

describe('AnnotationsContent', () => {
  describe('loading', () => {
    it('shows a loading status under its breadcrumb', () => {
      renderContent(aState({ content: null }))

      expect(screen.getByRole('status').textContent).toBe('Loading')
      expect(screen.queryByRole('searchbox')).toBeNull()
      expect(screen.getByRole('navigation', { name: 'You are here' }).textContent).toBe('Annotations')
    })

    it('names itself and leaves the app its own back event, which the ViewModel tracks', () => {
      const labels = new ScreenLabels()
      const events = fakeEvents()
      render(
        <ScreenLabelsContext value={labels}>
          <ScreenIdContext value="annotations">
            <AnnotationsContent state={aState({ content: null })} bookNames={bookNames} events={events} />
          </ScreenIdContext>
        </ScreenLabelsContext>,
      )

      labels.back('annotations')?.()

      expect(labels.snapshot().get('annotations')).toBe('Annotations')
      expect(events.handleBackClick).toHaveBeenCalledOnce()
    })
  })

  describe('empty', () => {
    it('explains how to mark a verse when nothing is marked', () => {
      renderContent(aState({ content: aContent({ totalCount: 0, shownCount: 0, groups: [] }) }))

      expect(screen.getByRole('heading', { name: 'Nothing marked yet' })).toBeTruthy()
      expect(screen.queryByRole('searchbox')).toBeNull()
    })

    it('offers the versions that have marks', () => {
      const content = aContent({
        totalCount: 0,
        shownCount: 0,
        groups: [],
        otherVersions: [{ bibleVersionId: 'nvi', versionAbbreviation: 'NVI', count: 3 }],
      })
      const { events } = renderContent(aState({ content }))

      expect(screen.getByRole('heading', { name: 'Nothing marked in this version' })).toBeTruthy()
      expect(screen.getByText('3 marks in NVI')).toBeTruthy()
      fireEvent.click(screen.getByRole('button', { name: 'Use NVI' }))
      expect(events.handleUseVersionClick).toHaveBeenCalledWith('nvi', true)
    })
  })

  describe('list', () => {
    it('groups the passages under their dates, with the count in the header', () => {
      renderContent(aState())

      const today = screen.getByRole('region', { name: 'Today' })
      expect(within(today).getByText('John 3:16-17')).toBeTruthy()
      expect(within(today).getByText('For God so loved the world')).toBeTruthy()
      const august = screen.getByRole('region', { name: 'August' })
      expect(within(august).getByText('“First promise”')).toBeTruthy()
      expect(screen.getByText('2 items')).toBeTruthy()
    })

    it('opens a passage in its chapter', () => {
      const { events } = renderContent(aState())

      fireEvent.click(screen.getByText('John 3:16-17'))

      expect(events.handleItemClick).toHaveBeenCalledWith(highlighted.key)
    })

    it('offers the other versions above the list', () => {
      const content = aContent({ otherVersions: [{ bibleVersionId: 'nvi', versionAbbreviation: 'NVI', count: 1 }] })
      const { events } = renderContent(aState({ content }))

      fireEvent.click(screen.getByRole('button', { name: 'Use NVI' }))

      expect(events.handleUseVersionClick).toHaveBeenCalledWith('nvi', false)
    })

    it('reports the item menu opening and a dismissal', () => {
      const { events } = renderContent(aState())

      const menu = openMenu('More options, Genesis 3:15')
      fireEvent.keyDown(menu, { key: 'Escape' })

      expect(events.handleItemMenuOpen).toHaveBeenCalledWith(noted.key)
      expect(events.handleItemMenuDismiss).toHaveBeenCalledOnce()
    })

    it('sends each item menu option without reporting a dismissal', () => {
      const { events } = renderContent(aState())

      expect(within(openMenu('More options, Genesis 3:15')).getByRole('menuitem', { name: 'Edit note' })).toBeTruthy()
      fireEvent.click(screen.getByRole('menuitem', { name: 'Edit note' }))
      fireEvent.click(within(openMenu('More options, John 3:16-17')).getByRole('menuitem', { name: 'Add note' }))
      fireEvent.click(within(openMenu('More options, John 3:16-17')).getByRole('menuitem', { name: 'Open in chapter' }))
      fireEvent.click(within(openMenu('More options, John 3:16-17')).getByRole('menuitem', { name: 'Share' }))
      fireEvent.click(within(openMenu('More options, John 3:16-17')).getByRole('menuitem', { name: 'Remove' }))

      expect(events.handleNoteClick.mock.calls).toEqual([[noted.key], [highlighted.key]])
      expect(events.handleOpenInChapterClick).toHaveBeenCalledWith(highlighted.key)
      expect(events.handleShareClick).toHaveBeenCalledWith(highlighted.key)
      expect(events.handleRemoveClick).toHaveBeenCalledWith(highlighted.key)
      expect(events.handleItemMenuDismiss).not.toHaveBeenCalled()
    })
  })

  describe('search', () => {
    it('sends what is typed and the clear button', () => {
      const { events } = renderContent(aState())

      fireEvent.change(screen.getByRole('searchbox', { name: 'Search' }), { target: { value: 'love' } })
      fireEvent.click(screen.getByRole('button', { name: 'Clear search' }))

      expect(events.handleSearchQueryChange).toHaveBeenCalledWith('love')
      expect(events.handleSearchClear).toHaveBeenCalledOnce()
    })

    it('says nothing matches the query, with a way to clear the filters', () => {
      const { events } = renderContent(
        aState({ searchQuery: ' love ', content: aContent({ shownCount: 0, groups: [] }) }),
      )

      expect(screen.getByRole('heading', { name: 'No results for “love”' })).toBeTruthy()
      expect(screen.getByText('We search the reference, the verse text and the notes.')).toBeTruthy()
      fireEvent.click(screen.getByRole('button', { name: 'Clear filters' }))
      expect(events.handleClearFilters).toHaveBeenCalledOnce()
    })

    it('empties the field when the filters are cleared, which clears the query too', () => {
      const { events } = renderContent(aState({ content: aContent({ hasActiveFilters: true }) }))

      fireEvent.change(screen.getByRole('searchbox', { name: 'Search' }), { target: { value: 'love' } })
      fireEvent.click(screen.getByRole('button', { name: 'Clear' }))

      expect(events.handleClearFilters).toHaveBeenCalledOnce()
      expect(screen.getByRole<HTMLInputElement>('searchbox', { name: 'Search' }).value).toBe('')
    })

    it('says nothing matches the filters without a query', () => {
      renderContent(aState({ content: aContent({ shownCount: 0, groups: [], hasActiveFilters: true }) }))

      expect(screen.getByRole('heading', { name: 'No items match these filters' })).toBeTruthy()
      expect(screen.queryByText('2 items')).toBeNull()
    })
  })

  describe('filters', () => {
    it('toggles a type', () => {
      const { events } = renderContent(aState())

      expect(screen.getByRole('button', { name: 'All' }).getAttribute('aria-pressed')).toBe('true')
      fireEvent.click(screen.getByRole('button', { name: 'Notes' }))

      expect(events.handleTypeFilterClick).toHaveBeenCalledWith('notes')
    })

    it('picks a book from its menu, with the counts, without reporting a dismissal', () => {
      const { events } = renderContent(aState())

      const menu = openMenu('Book')
      expect(within(menu).getByRole('menuitemcheckbox', { name: 'All books (2)' }).getAttribute('aria-checked')).toBe(
        'true',
      )
      fireEvent.click(within(menu).getByRole('menuitemcheckbox', { name: 'Genesis (1)' }))

      expect(events.handleBookMenuOpen).toHaveBeenCalledOnce()
      expect(events.handleBookSelect).toHaveBeenCalledWith('GEN')
      expect(events.handleFilterMenuDismiss).not.toHaveBeenCalled()
    })

    it('picks every book again and names the selected book on its button', () => {
      const content = aContent({
        selectedBookId: 'JHN',
        bookFilters: [
          { bookId: null, count: 2, isSelected: false },
          { bookId: 'JHN', count: 1, isSelected: true },
        ],
      })
      const { events } = renderContent(aState({ content }))

      fireEvent.click(within(openMenu('John')).getByRole('menuitemcheckbox', { name: 'All books (2)' }))

      expect(events.handleBookSelect).toHaveBeenCalledWith(null)
    })

    it('reports a dismissed period menu, and leaves the count out of an unapplied custom range', () => {
      const { events } = renderContent(aState())

      const menu = openMenu('Date')
      expect(within(menu).getByRole('menuitemcheckbox', { name: 'Custom' })).toBeTruthy()
      fireEvent.keyDown(menu, { key: 'Escape' })

      expect(events.handlePeriodMenuOpen).toHaveBeenCalledOnce()
      expect(events.handleFilterMenuDismiss).toHaveBeenCalledOnce()
    })

    it('picks a period and shows the applied range on the button', () => {
      const content = aContent({
        selectedPeriod: 'custom',
        customRangeStart: '2026-09-20',
        customRangeEnd: '2026-09-26',
        periodFilters: [{ period: 'custom', count: 1, isSelected: true }],
      })
      const { events } = renderContent(aState({ content }))

      fireEvent.click(within(openMenu('Sep 20 – Sep 26')).getByRole('menuitemcheckbox', { name: 'Sep 20 – Sep 26 (1)' }))

      expect(events.handlePeriodSelect).toHaveBeenCalledWith('custom')
    })

    it('toggles a color by its key and clears the filters', () => {
      const content = aContent({
        hasActiveFilters: true,
        colorFilters: [{ color: yellow, count: 1, isSelected: true }],
      })
      const { events } = renderContent(aState({ content }))

      const yellowToggle = screen.getByRole('button', { name: 'Filter by Yellow' })
      expect(yellowToggle.getAttribute('aria-pressed')).toBe('true')
      fireEvent.click(yellowToggle)
      fireEvent.click(screen.getByRole('button', { name: 'Clear' }))

      expect(events.handleColorFilterClick).toHaveBeenCalledWith('yellow')
      expect(events.handleClearFilters).toHaveBeenCalledOnce()
    })

    it('hides the clear button without active filters', () => {
      renderContent(aState())

      expect(screen.queryByRole('button', { name: 'Clear' })).toBeNull()
      expect(screen.getByRole('button', { name: 'Filter by custom color' })).toBeTruthy()
    })
  })

  describe('custom range', () => {
    function rangeDialog() {
      return screen.getByRole('dialog', { name: 'Custom' })
    }

    it('applies a range, the end optional', () => {
      const { events } = renderContent(aState({ isCustomRangePickerOpen: true }))

      const apply = within(rangeDialog()).getByRole('button', { name: 'Apply' })
      expect(apply.hasAttribute('disabled')).toBe(true)
      fireEvent.change(screen.getByLabelText('Start date'), { target: { value: '2026-09-20' } })
      fireEvent.click(apply)
      fireEvent.change(screen.getByLabelText('End date'), { target: { value: '2026-09-22' } })
      fireEvent.click(apply)

      expect(events.handleCustomRangeApply.mock.calls).toEqual([
        ['2026-09-20', null],
        ['2026-09-20', '2026-09-22'],
      ])
    })

    it('starts from the applied range and refuses a day after today', () => {
      const content = aContent({ customRangeStart: '2026-09-01', customRangeEnd: '2026-09-02' })
      const { events } = renderContent(aState({ content, isCustomRangePickerOpen: true }))

      expect(screen.getByLabelText<HTMLInputElement>('Start date').value).toBe('2026-09-01')
      fireEvent.change(screen.getByLabelText('End date'), { target: { value: '2026-09-27' } })
      fireEvent.click(within(rangeDialog()).getByRole('button', { name: 'Apply' }))

      expect(events.handleCustomRangeApply).not.toHaveBeenCalled()
    })

    it('dismisses on cancel', () => {
      const { events } = renderContent(aState({ isCustomRangePickerOpen: true }))

      fireEvent.click(within(rangeDialog()).getByRole('button', { name: 'Cancel' }))

      expect(events.handleCustomRangeDismiss).toHaveBeenCalledOnce()
    })

    it('dismisses when a screen covers this one', () => {
      const { events, rerender } = renderContent(aState({ isCustomRangePickerOpen: true }))

      rerender(aState({ isCustomRangePickerOpen: true }), false)

      expect(events.handleCustomRangeDismiss).toHaveBeenCalledOnce()
      expect(screen.queryByRole('dialog')).toBeNull()
    })
  })

  describe('removal', () => {
    it('names the passage and confirms once', () => {
      const { events } = renderContent(aState({ pendingRemoval: highlighted }))

      const dialog = screen.getByRole('alertdialog', { name: 'Remove John 3:16-17?' })
      fireEvent.click(within(dialog).getByRole('button', { name: 'Remove' }))
      fireEvent.keyDown(dialog, { key: 'Escape' })

      expect(events.handleRemoveConfirm).toHaveBeenCalledOnce()
      expect(events.handleRemoveCancel).not.toHaveBeenCalled()
    })

    it('cancels', () => {
      const { events } = renderContent(aState({ pendingRemoval: noted }))

      fireEvent.click(screen.getByRole('button', { name: 'Cancel' }))

      expect(events.handleRemoveCancel).toHaveBeenCalledOnce()
    })

    it('leaves the page clickable once the removal opened from the item menu is cancelled', () => {
      const { events, rerender } = renderContent(aState())

      const menu = openMenu('More options, John 3:16-17')
      // Why: a modal menu would block the page through body, which the dialog it opens can then leave blocked.
      expect(document.body.style.pointerEvents).toBe('')
      fireEvent.click(within(menu).getByRole('menuitem', { name: 'Remove' }))
      rerender(aState({ pendingRemoval: highlighted }))
      fireEvent.click(screen.getByRole('button', { name: 'Cancel' }))
      rerender(aState())

      expect(events.handleRemoveCancel).toHaveBeenCalledOnce()
      expect(screen.queryByRole('alertdialog')).toBeNull()
      expect(document.body.style.pointerEvents).toBe('')
    })

    it('cancels when a screen covers this one', () => {
      const { events } = renderContent(aState({ pendingRemoval: noted }), fakeEvents(), false)

      expect(events.handleRemoveCancel).toHaveBeenCalledOnce()
      expect(screen.queryByRole('alertdialog')).toBeNull()
    })
  })
})
