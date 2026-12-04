import { BookX } from 'lucide-react'
import { useId, type CSSProperties } from 'react'

import { LoadingState } from '@/components/LoadingState'
import { Skeleton } from '@/components/ui/skeleton'
import type { BookTitles } from '@/bridge/useBookTitles'
import { useMessages } from '@/i18n/I18nProvider'
import { cn } from '@/lib/utils'
import { BookCard, BookRow } from './BookItem'
import { BooksToolbar } from './BooksToolbar'
import type { Book, BooksEvents, BooksState } from './model'
import { TestamentSwitch } from './TestamentSwitch'

function EmptyState() {
  const strings = useMessages().books
  return (
    <div role="status" className="flex flex-col items-center gap-2 px-6 pt-16 text-center">
      <BookX aria-hidden className="size-10 text-muted-foreground" strokeWidth={1.6} />
      <p className="text-lg leading-7 font-semibold">{strings.emptyTitle}</p>
      <p className="text-sm text-muted-foreground">{strings.emptyMessage}</p>
    </div>
  )
}

/*
 * Why: a row stretched over a wide screen is hard to follow, so from about 600 of width the list comes in two columns
 * read one after the other (down the left, then the right), each a card of its own. One list in a grid that flows by
 * column keeps that reading order for the keyboard and for screen readers; narrower (a phone, or the list beside an
 * open book) it is one column again.
 */
function BookList({ books, state, events }: { books: readonly Book[]; state: BooksState; events: BooksEvents }) {
  const rows = Math.ceil(books.length / 2)
  const isSplit = books.length > 1
  return (
    <ul
      style={{ '--rows': rows } as CSSProperties}
      className="grid @[600px]:grid-flow-col @[600px]:grid-cols-2 @[600px]:grid-rows-[repeat(var(--rows),auto)] @[600px]:gap-x-4"
    >
      {books.map((book, index) => (
        <BookRow
          key={book.id}
          book={book}
          searchQuery={state.searchQuery}
          onFavoriteToggle={(bookId) => {
            events.handleFavoriteToggle(bookId)
          }}
          onBookClick={(bookId) => {
            events.handleBookClick(bookId)
          }}
          className={cn(
            index === 0 && 'rounded-t-xl border-t',
            index === books.length - 1 && 'rounded-b-xl',
            isSplit && index === rows - 1 && '@[600px]:rounded-b-xl',
            isSplit && index === rows && '@[600px]:rounded-t-xl @[600px]:border-t',
          )}
        />
      ))}
    </ul>
  )
}

/** The books as a grid of cards: two columns, three and four as the width allows. */
function BookGrid({ books, state, events }: { books: readonly Book[]; state: BooksState; events: BooksEvents }) {
  return (
    <ul className="grid grid-cols-2 gap-3 @[600px]:grid-cols-3 @[700px]:grid-cols-4">
      {books.map((book) => (
        <BookCard
          key={book.id}
          book={book}
          searchQuery={state.searchQuery}
          onFavoriteToggle={(bookId) => {
            events.handleFavoriteToggle(bookId)
          }}
          onBookClick={(bookId) => {
            events.handleBookClick(bookId)
          }}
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
      <h2 id={titleId} className="text-sm leading-5 font-semibold text-muted-foreground">
        {title}
      </h2>
      {state.layout === 'grid' ? (
        <BookGrid books={books} state={state} events={events} />
      ) : (
        <BookList books={books} state={state} events={events} />
      )}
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

const block = 'rounded-lg motion-reduce:animate-none'

/** The Books tab while its books or titles load: the toolbar and two groups as shapes. */
export function BooksSkeleton() {
  return (
    <div className="mx-auto flex max-w-4xl flex-col gap-4">
      <LoadingState isVisuallyHidden />
      <div aria-hidden className="flex flex-col gap-4">
        <Skeleton className={cn(block, 'h-9')} />
        <Skeleton className={cn(block, 'mt-1 h-3 w-24')} />
        <Skeleton className={cn(block, 'h-[280px]')} />
        <Skeleton className={cn(block, 'mt-1 h-3 w-32')} />
        <Skeleton className={cn(block, 'h-[300px]')} />
      </div>
    </div>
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
  if (!state || !titles) return <BooksSkeleton />
  return (
    <div className="@container mx-auto flex max-w-4xl flex-col gap-4">
      <div className="sticky top-(--header-height,0px) z-[5] -mx-4 -mt-3 flex flex-col gap-4 bg-background/90 px-4 py-3 backdrop-blur">
        <BooksToolbar state={state} events={events} />
        {state.showsTestamentToggle && (
          <div className="w-fit max-w-full">
            <TestamentSwitch
              testament={state.testament}
              titles={titles.testaments}
              onTestamentChange={(testament) => {
                events.handleTestamentSelect(testament)
              }}
            />
          </div>
        )}
      </div>
      <BookSections state={state} titles={titles} events={events} />
    </div>
  )
}
