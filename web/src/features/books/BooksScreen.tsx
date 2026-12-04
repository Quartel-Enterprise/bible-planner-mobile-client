import { BooksPresenter, loadBookTitles, type JsBooksState } from 'bibleplanner-shared'
import { use } from 'react'

import { useBookTitles } from '@/bridge/useBookTitles'
import { useAction, usePresenter, useWatch } from '@/bridge/usePresenter'
import { scrollBehavior } from '@/lib/utils'
import { BooksContent, BooksSkeleton } from './BooksContent'
import { OpenBookContext } from './openBook'

/** Shows the books from the top after a search, filter, sort, testament or layout change, as the ViewModel asks. */
function scrollBooksToTop() {
  window.scrollTo({ top: 0, behavior: scrollBehavior() })
}

/** The Books tab over the shared BooksViewModel, through its presenter. */
export function BooksScreen() {
  const presenter = usePresenter(() => new BooksPresenter())
  const state = useWatch(presenter, (p, onChange: (state: JsBooksState | null | undefined) => void) =>
    p.observeState(onChange),
  )
  useAction(presenter, (p, onAction) => p.observeScrollToTop(onAction), scrollBooksToTop)
  const titles = useBookTitles(loadBookTitles)
  const openBook = use(OpenBookContext)
  // Why: until the presenter exists there is nothing to send events to, and no state to draw anyway.
  if (!presenter) return <BooksSkeleton />
  return <BooksContent state={state} titles={titles} events={presenter} openBook={openBook} />
}
