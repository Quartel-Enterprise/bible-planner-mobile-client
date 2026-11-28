import { BooksPresenter, loadBookTitles, type JsBooksState } from 'bibleplanner-shared'

import { useBookTitles } from '@/bridge/useBookTitles'
import { useAction, usePresenter, useWatch } from '@/bridge/usePresenter'
import { BooksContent } from './BooksContent'
import type { BooksEvents } from './model'

function prefersReducedMotion(): boolean {
  return window.matchMedia('(prefers-reduced-motion: reduce)').matches
}

/** Shows the books from the top after a search, filter, sort, testament or layout change, as the ViewModel asks. */
function scrollBooksToTop() {
  window.scrollTo({ top: 0, behavior: prefersReducedMotion() ? 'auto' : 'smooth' })
}

/** The Books tab over the shared BooksViewModel, through its presenter. */
export function BooksScreen() {
  const presenter = usePresenter(() => new BooksPresenter())
  const state = useWatch(presenter, (p, onChange: (state: JsBooksState | null | undefined) => void) =>
    p.observeState(onChange),
  )
  useAction(presenter, (p, onAction) => p.observeScrollToTop(onAction), scrollBooksToTop)
  const titles = useBookTitles(loadBookTitles)
  return <BooksContent state={state} titles={titles} events={presenter ?? noEvents} />
}

const ignore = () => undefined

/** Before the presenter exists nothing is drawn that sends an event, but the content still needs a target. */
const noEvents: BooksEvents = {
  handleSearchQueryChange: ignore,
  handleClearSearch: ignore,
  handleTestamentSelect: ignore,
  handleFilterToggle: ignore,
  handleFilterMenuOpenChange: ignore,
  handleSortOrderSelect: ignore,
  handleSortMenuOpenChange: ignore,
  handleLayoutSelect: ignore,
  handleFavoriteToggle: ignore,
}
