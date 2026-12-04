import { BookX } from 'lucide-react'
import { useId, type CSSProperties } from 'react'

import { LoadingState } from '@/components/LoadingState'
import { SkeletonBlock } from '@/components/SkeletonBlock'
import type { BookTitles } from '@/bridge/useBookTitles'
import { useMessages } from '@/i18n/I18nProvider'
import { cn } from '@/lib/utils'
import { BookCard, BookRow } from './BookItem'
import { BooksToolbar } from './BooksToolbar'
import type { Book, BooksEvents, BooksState } from './model'
import type { OpenBook } from './openBook'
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

/** What every book of a section shares: the search its name marks, and the events it sends. */
interface BookItemActions {
  searchQuery: string
  /** The book open beside the books, if one is. */
  openBookId: string | null
  onFavoriteToggle: (bookId: string) => void
  onBookClick: (bookId: string) => void
}

/*
 * Why: a row stretched over a wide screen is hard to follow, so from about 600 of width the list comes in two columns
 * read one after the other (down the left, then the right), each a card of its own. One list in a grid that flows by
 * column keeps that reading order for the keyboard and for screen readers; narrower (a phone, or the list beside an
 * open book) it is one column again.
 */
function BookList({ books, actions }: { books: readonly Book[]; actions: BookItemActions }) {
  const rows = Math.ceil(books.length / 2)
  const isSplit = books.length > 1
  return (
    <ul
      style={{ '--rows': rows } as CSSProperties}
      className="grid @books:grid-flow-col @books:grid-cols-2 @books:grid-rows-[repeat(var(--rows),auto)] @books:gap-x-4"
    >
      {books.map((book, index) => (
        <BookRow
          key={book.id}
          book={book}
          isOpen={book.id === actions.openBookId}
          searchQuery={actions.searchQuery}
          onFavoriteToggle={actions.onFavoriteToggle}
          onBookClick={actions.onBookClick}
          // Why: the list's own ends come from first: and last: in the row; only the column split needs the index.
          className={cn(
            isSplit && index === rows - 1 && '@books:rounded-b-xl',
            isSplit && index === rows && '@books:rounded-t-xl @books:border-t',
          )}
        />
      ))}
    </ul>
  )
}

/** The books as a grid of cards: two columns, three and four as the width allows. */
function BookGrid({ books, actions }: { books: readonly Book[]; actions: BookItemActions }) {
  return (
    <ul className="grid grid-cols-2 gap-3 @books:grid-cols-3 @books-wide:grid-cols-4">
      {books.map((book) => (
        <BookCard
          key={book.id}
          book={book}
          isOpen={book.id === actions.openBookId}
          searchQuery={actions.searchQuery}
          onFavoriteToggle={actions.onFavoriteToggle}
          onBookClick={actions.onBookClick}
        />
      ))}
    </ul>
  )
}

/** What the sections share: the state they draw, the open book, and where a click on a book goes. */
interface SectionProps {
  state: BooksState
  openBookId: string | null
  onBookClick: (bookId: string) => void
  events: BooksEvents
}

/** A titled part of the books: a book group, or the count of the books a search or filter found. */
function BookSection({
  title,
  books,
  state,
  openBookId,
  onBookClick,
  events,
}: SectionProps & { title: string; books: readonly Book[] }) {
  const titleId = useId()
  const actions: BookItemActions = {
    searchQuery: state.searchQuery,
    openBookId,
    onFavoriteToggle: (bookId) => {
      events.handleFavoriteToggle(bookId)
    },
    onBookClick,
  }
  return (
    <section aria-labelledby={titleId} className="flex flex-col gap-2">
      <h2 id={titleId} className="text-sm leading-5 font-semibold text-muted-foreground">
        {title}
      </h2>
      {state.layout === 'grid' ? (
        <BookGrid books={books} actions={actions} />
      ) : (
        <BookList books={books} actions={actions} />
      )}
    </section>
  )
}

/*
 * Why: as on the other UIs, a search, filter or sort shows every match in one list with its count and hides the
 * testament toggle; otherwise the books of the selected testament come by group.
 */
function BookSections({ titles, ...section }: SectionProps & { titles: BookTitles }) {
  const { state } = section
  const strings = useMessages().books
  if (!state.showsTestamentToggle) {
    if (state.filteredBooks.length === 0) return <EmptyState />
    return (
      <BookSection
        title={strings.booksCount(state.filteredBooks.length)}
        books={state.filteredBooks}
        {...section}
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
          {...section}
        />
      ))}
    </>
  )
}

/** The Books tab while its books or titles load: the toolbar and two groups as shapes. */
export function BooksSkeleton() {
  return (
    <div className="mx-auto flex max-w-4xl flex-col gap-4">
      <LoadingState isVisuallyHidden />
      <SkeletonBlock className="h-9" />
      <SkeletonBlock className="mt-1 h-3 w-24" />
      <SkeletonBlock className="h-[280px]" />
      <SkeletonBlock className="mt-1 h-3 w-32" />
      <SkeletonBlock className="h-[300px]" />
    </div>
  )
}

interface Props {
  /** null until the presenter's first state, while the books load and while the books table is still empty. */
  state: BooksState | null | undefined
  /** null until the group and testament titles are read from the shared resources. */
  titles: BookTitles | null
  events: BooksEvents
  /** The book the main screen shows beside the books, and how to close it; null while none is open. */
  openBook: OpenBook | null
}

/**
 * The Books tab: search, filters and view options above the books by group, or the books a search or filter found.
 * A book opens its details through the shared back stack, and has a favorite toggle. It only draws the state and sends
 * events; BooksScreen connects it to the shared ViewModel.
 */
export function BooksContent({ state, titles, events, openBook }: Props) {
  if (!state || !titles) return <BooksSkeleton />
  /*
   * Why: the ViewModel pushes a book on every click. With one already open beside the books, the open one is popped
   * first, so the back stack holds one book and closing it returns to the books; the open book's own row does nothing.
   */
  const onBookClick = (bookId: string) => {
    if (bookId === openBook?.bookId) return
    openBook?.close()
    events.handleBookClick(bookId)
  }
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
      <BookSections
        state={state}
        titles={titles}
        openBookId={openBook?.bookId ?? null}
        onBookClick={onBookClick}
        events={events}
      />
    </div>
  )
}
