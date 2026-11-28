import { Book as BookIcon, CircleCheck, Heart } from 'lucide-react'
import { useId } from 'react'

import { Progress } from '@/components/ui/progress'
import { useMessages } from '@/i18n/I18nProvider'
import { cn } from '@/lib/utils'
import { highlightMatch } from './format'
import type { Book } from './model'

interface Props {
  book: Book
  searchQuery: string
  onFavoriteToggle: (bookId: string) => void
  onBookClick: (bookId: string) => void
}

function StatusIcon({ isCompleted, className }: { isCompleted: boolean; className?: string }) {
  const Icon = isCompleted ? CircleCheck : BookIcon
  return (
    <Icon
      aria-hidden
      className={cn(isCompleted ? 'text-green-600 dark:text-green-400' : 'text-primary', 'shrink-0', className)}
    />
  )
}

/*
 * The name, with the part the search matched in bold and the primary color, as the other UIs mark it. It is the button
 * that opens the book, stretched over the whole row or card (the item is its positioned ancestor), so the favorite
 * toggle stays a separate button above it instead of one nested inside. className styles the text itself, so a line
 * clamp holds the name directly.
 */
function BookName({
  id,
  book,
  searchQuery,
  onBookClick,
  className,
}: {
  id: string
  book: Book
  searchQuery: string
  onBookClick: (bookId: string) => void
  className?: string
}) {
  return (
    <p id={id} className="font-semibold">
      <button
        type="button"
        className="block w-full text-left outline-none after:absolute after:inset-0 after:rounded-[inherit] focus-visible:after:ring-[3px] focus-visible:after:ring-ring/50"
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
      <Progress
        aria-hidden
        value={book.progress * 100}
        className={cn(book.isCompleted && 'bg-green-600/20 [&>*]:bg-green-600 dark:[&>*]:bg-green-400')}
      />
      <div aria-hidden className="flex justify-between gap-2 text-xs text-muted-foreground tabular-nums">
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
        className={cn('size-5', book.isFavorite ? 'fill-current text-rose-600 dark:text-rose-400' : 'text-muted-foreground')}
      />
    </button>
  )
}

/** A book in the list layout: its status, name and chapter progress, and a favorite toggle; the row opens the book. */
export function BookRow(props: Props) {
  const nameId = useId()
  return (
    <li className="relative flex items-center gap-3 px-4 py-3 hover:bg-accent/50">
      <StatusIcon isCompleted={props.book.isCompleted} className="size-6" />
      <div className="flex min-w-0 flex-1 flex-col gap-1.5">
        <BookName id={nameId} book={props.book} searchQuery={props.searchQuery} onBookClick={props.onBookClick} />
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
    <li className="relative flex flex-col gap-3 rounded-xl border bg-card p-4 text-card-foreground hover:bg-accent/50">
      <div className="flex items-start justify-between gap-2">
        <StatusIcon isCompleted={props.book.isCompleted} className="mt-1 size-6" />
        <FavoriteButton {...props} nameId={nameId} />
      </div>
      <BookName
        id={nameId}
        book={props.book}
        searchQuery={props.searchQuery}
        onBookClick={props.onBookClick}
        className="line-clamp-2 min-h-[2lh]"
      />
      <BookProgress book={props.book} />
    </li>
  )
}
