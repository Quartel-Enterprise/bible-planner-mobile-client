import { Book as BookIcon, Heart } from 'lucide-react'
import { useId } from 'react'

import { CheckDot } from '@/components/CheckDot'
import { Progress } from '@/components/ui/progress'
import { useMessages } from '@/i18n/I18nProvider'
import { cn } from '@/lib/utils'
import { highlightMatch } from './format'
import type { Book } from './model'

interface Props {
  book: Book
  /** Whether the book is the one open beside the books. */
  isOpen: boolean
  searchQuery: string
  onFavoriteToggle: (bookId: string) => void
  onBookClick: (bookId: string) => void
}

/** The hover of a row or a card: the accent mixed into the card's own surface, which each item paints itself. */
const hoverTint = 'hover:bg-[color-mix(in_srgb,var(--accent)_50%,var(--card))]'

/** The faint primary tint of the book that is open beside the books, over the card's own surface. */
const openTint =
  'bg-[color-mix(in_srgb,var(--primary)_6%,var(--card))] hover:bg-[color-mix(in_srgb,var(--primary)_10%,var(--card))]'

/** A book in primary, or the check of a completed one. */
function StatusIcon({ isCompleted }: { isCompleted: boolean }) {
  if (isCompleted) return <CheckDot />
  return <BookIcon aria-hidden className="size-[18px] shrink-0 text-primary" />
}

/*
 * The name, with the part the search matched in bold and the primary color, as the other UIs mark it. It is the button
 * that opens the book, stretched over the whole row or card (the item is its positioned ancestor), so the favorite
 * toggle stays a separate button above it instead of one nested inside. Its focus ring is drawn inside the item, which
 * clips it to its own corners. className styles the text itself, so a line clamp holds the name directly.
 */
function BookName({
  id,
  book,
  searchQuery,
  onBookClick,
  weight,
  isOpen,
  className,
}: {
  id: string
  book: Book
  isOpen: boolean
  searchQuery: string
  onBookClick: (bookId: string) => void
  /** The weight of the name: medium in a row, semibold on a card. */
  weight: 'font-medium' | 'font-semibold'
  className?: string
}) {
  return (
    <p id={id} className={cn('text-sm leading-5', weight)}>
      <button
        type="button"
        className="block w-full text-left outline-none after:absolute after:inset-0 focus-visible:after:ring-[3px] focus-visible:after:ring-ring/50 focus-visible:after:ring-inset"
        aria-current={isOpen ? 'true' : undefined}
        onClick={() => {
          onBookClick(book.id)
        }}
      >
        <span className={cn('block', className)}>
          {highlightMatch(book.name, searchQuery).map((segment, index) =>
            segment.isMatch ? (
              <mark key={index} className="bg-transparent font-bold text-primary">
                {segment.text}
              </mark>
            ) : (
              segment.text
            ),
          )}
        </span>
      </button>
    </p>
  )
}

/** The chapters read, the percentage and a bar; a screen reader hears one sentence instead of "3 slash 50". */
function BookProgress({ book }: { book: Book }) {
  const strings = useMessages().books
  return (
    <div className="flex flex-col gap-1">
      <Progress aria-hidden className="h-1" value={book.progress * 100} />
      <div aria-hidden className="flex justify-between gap-2 text-xs leading-4 text-muted-foreground tabular-nums">
        <span>{book.chapterProgressText}</span>
        <span>{book.percentageText}</span>
      </div>
      <span className="sr-only">
        {strings.progress(book.chapterProgressText, book.percentageText)}
        {book.isCompleted && `, ${strings.completed}`}
      </span>
    </div>
  )
}

/** A toggle, pressed while the book is a favorite; the book's name describes which one it is. */
function FavoriteButton({ book, nameId, onFavoriteToggle }: Props & { nameId: string }) {
  const strings = useMessages().books
  return (
    <button
      type="button"
      aria-label={strings.favorite}
      aria-describedby={nameId}
      aria-pressed={book.isFavorite}
      onClick={() => {
        onFavoriteToggle(book.id)
      }}
      className="relative z-[1] inline-flex size-9 shrink-0 items-center justify-center rounded-full transition-colors outline-none hover:bg-accent focus-visible:ring-[3px] focus-visible:ring-ring/50"
    >
      <Heart
        aria-hidden
        className={cn('size-[18px]', book.isFavorite ? 'fill-current text-primary' : 'text-muted-foreground')}
      />
    </button>
  )
}

/**
 * A book in the list layout: its status, name and chapter progress, and a favorite toggle; the row opens the book.
 * The rows of a list draw one card between them: each has the side borders and its lower one, and the first and last
 * round the card's corners; className adds the corners where a second column starts.
 */
export function BookRow({ className, ...props }: Props & { className?: string }) {
  const nameId = useId()
  return (
    <li
      className={cn(
        'relative flex min-h-[52px] items-center gap-3 overflow-hidden border-x border-b bg-card px-4 py-2 text-card-foreground first:rounded-t-xl first:border-t last:rounded-b-xl',
        props.isOpen ? openTint : hoverTint,
        className,
      )}
    >
      <StatusIcon isCompleted={props.book.isCompleted} />
      <div className="flex min-w-0 flex-1 flex-col gap-1.5">
        <BookName
          id={nameId}
          book={props.book}
          searchQuery={props.searchQuery}
          onBookClick={props.onBookClick}
          isOpen={props.isOpen}
          weight="font-medium"
          className="truncate"
        />
        <BookProgress book={props.book} />
      </div>
      <FavoriteButton {...props} nameId={nameId} />
    </li>
  )
}

/** A book in the grid layout: a card with its status, name and chapter progress, and a favorite toggle; it opens the book. */
export function BookCard(props: Props) {
  const nameId = useId()
  return (
    <li
      className={cn(
        'relative flex flex-col gap-1.5 overflow-hidden rounded-xl border bg-card p-3.5 text-card-foreground shadow-sm',
        props.isOpen ? openTint : hoverTint,
      )}
    >
      <div className="flex min-h-7 items-center justify-between gap-2">
        <StatusIcon isCompleted={props.book.isCompleted} />
        <span className="-m-1.5 flex">
          <FavoriteButton {...props} nameId={nameId} />
        </span>
      </div>
      <BookName
        id={nameId}
        book={props.book}
        searchQuery={props.searchQuery}
        onBookClick={props.onBookClick}
        isOpen={props.isOpen}
        weight="font-semibold"
        className="line-clamp-2 min-h-[2lh]"
      />
      <BookProgress book={props.book} />
    </li>
  )
}
