import { BookX } from 'lucide-react'
import { useId } from 'react'

import { LoadingState } from '@/components/LoadingState'
import type { BookTitles } from '@/bridge/useBookTitles'
import { useMessages } from '@/i18n/I18nProvider'
import { BookCard, BookRow } from './BookItem'
import { BooksToolbar } from './BooksToolbar'
import type { Book, BooksEvents, BooksState } from './model'
import { TestamentSwitch } from './TestamentSwitch'

function EmptyState() {
  const strings = useMessages().books
  return (
    <div role="status" className="flex flex-col items-center gap-2 py-16 text-center">
      <BookX aria-hidden className="size-10 text-muted-foreground" />
      <p className="font-semibold">{strings.emptyTitle}</p>
      <p className="text-sm text-muted-foreground">{strings.emptyMessage}</p>
    </div>
  )
}

/** The books as rows of one card in the list layout, or as a grid of cards. */
function BookCollection({ books, state, events }: { books: readonly Book[]; state: BooksState; events: BooksEvents }) {
  const onFavoriteToggle = (bookId: string) => {
    events.handleFavoriteToggle(bookId)
  }
  const onBookClick = (bookId: string) => {
    events.handleBookClick(bookId)
  }
  if (state.layout === 'grid') {
    return (
      <ul className="grid grid-cols-2 gap-3 sm:grid-cols-3 lg:grid-cols-4">
        {books.map((book) => (
          <BookCard
            key={book.id}
            book={book}
            searchQuery={state.searchQuery}
            onFavoriteToggle={onFavoriteToggle}
            onBookClick={onBookClick}
          />
        ))}
      </ul>
    )
  }
  return (
    <ul className="divide-y overflow-hidden rounded-xl border bg-card text-card-foreground">
      {books.map((book) => (
        <BookRow
          key={book.id}
          book={book}
          searchQuery={state.searchQuery}
          onFavoriteToggle={onFavoriteToggle}
          onBookClick={onBookClick}
        />
      ))}
    </ul>
  )
}

/** A titled part of the books: a book group, or the count of the books a search or filter found. */
function BookSection({
  title,
  books,
  state,
  events,
}: {
  title: string
  books: readonly Book[]
  state: BooksState
  events: BooksEvents
}) {
  const titleId = useId()
  return (
    <section aria-labelledby={titleId} className="flex flex-col gap-2">
      <h2 id={titleId} className="px-1 text-sm font-semibold text-muted-foreground">
        {title}
      </h2>
      <BookCollection books={books} state={state} events={events} />
    </section>
  )
}

/*
 * Why: as on the other UIs, a search, filter or sort shows every match in one list with its count and hides the
 * testament toggle; otherwise the books of the selected testament come by group.
 */
function BookSections({ state, titles, events }: { state: BooksState; titles: BookTitles; events: BooksEvents }) {
  const strings = useMessages().books
  if (!state.showsTestamentToggle) {
    if (state.filteredBooks.length === 0) return <EmptyState />
    return (
      <BookSection
        title={strings.booksCount(state.filteredBooks.length)}
        books={state.filteredBooks}
        state={state}
        events={events}
      />
    )
  }
  if (state.groups.length === 0) return <EmptyState />
  return (
    <>
      {state.groups.map((group) => (
        <BookSection
          key={group.key}
          title={titles.groups.get(group.key) ?? group.key}
          books={group.books}
          state={state}
          events={events}
        />
      ))}
    </>
  )
}

interface Props {
  /** null until the presenter's first state, while the books load and while the books table is still empty. */
  state: BooksState | null | undefined
  /** null until the group and testament titles are read from the shared resources. */
  titles: BookTitles | null
  events: BooksEvents
}

/**
 * The Books tab: search, filters and view options above the books by group, or the books a search or filter found.
 * A book opens its details through the shared back stack, and has a favorite toggle. It only draws the state and sends
 * events; BooksScreen connects it to the shared ViewModel.
 */
export function BooksContent({ state, titles, events }: Props) {
  if (!state || !titles) return <LoadingState />
  return (
    <div className="mx-auto flex max-w-4xl flex-col gap-4">
      <div className="sticky top-(--header-height,4rem) z-[5] -mx-4 flex flex-col gap-3 bg-background/90 px-4 py-3 backdrop-blur">
        <BooksToolbar state={state} events={events} />
        {state.showsTestamentToggle && (
          <TestamentSwitch
            testament={state.testament}
            titles={titles.testaments}
            onTestamentChange={(testament) => {
              events.handleTestamentSelect(testament)
            }}
          />
        )}
      </div>
      <BookSections state={state} titles={titles} events={events} />
    </div>
  )
}
