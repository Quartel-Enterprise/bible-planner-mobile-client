import { Check, Heart } from 'lucide-react'
import { useId } from 'react'

import { LoadingState } from '@/components/LoadingState'
import { ScreenHeader } from '@/components/ScreenHeader'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card } from '@/components/ui/card'
import { Progress } from '@/components/ui/progress'
import { useLocale, useMessages } from '@/i18n/I18nProvider'
import { useOnce } from '@/lib/useOnce'
import { cn } from '@/lib/utils'
import type { BookChapter, BookDetailsEvents, BookDetailsState } from './model'

interface Props {
  /** null while the book loads. */
  state: BookDetailsState | null
  /** The book's name, empty until the names load. */
  bookName: string
  /** The book's group title, empty until the titles load. */
  groupTitle: string
  /** The book's synopsis, null until it loads. */
  synopsis: string | null
  events: BookDetailsEvents
}

function ProgressSection({ state }: { state: BookDetailsState }) {
  const { bookDetails: strings } = useMessages()
  const locale = useLocale()
  const headingId = useId()
  const percentage = new Intl.NumberFormat(locale, { style: 'percent', maximumFractionDigits: 0 }).format(
    state.totalChaptersCount > 0 ? Math.floor((state.readChaptersCount * 100) / state.totalChaptersCount) / 100 : 0,
  )
  return (
    <section aria-labelledby={headingId} className="flex flex-col gap-2">
      <h2 id={headingId} className="text-sm font-medium text-muted-foreground">
        {strings.readingProgress}
      </h2>
      <Card className="gap-3 p-4">
        <div className="flex items-baseline justify-between gap-2 tabular-nums">
          <p className="text-lg font-semibold">{strings.readCount(state.readChaptersCount, state.totalChaptersCount)}</p>
          <p className={cn('text-2xl font-bold', state.areAllChaptersRead ? 'text-green-600' : 'text-primary')}>
            {percentage}
          </p>
        </div>
        <Progress
          aria-label={strings.readingProgress}
          value={state.progress * 100}
          className={cn(state.areAllChaptersRead && '[&>*]:bg-green-600')}
        />
      </Card>
    </section>
  )
}

function SynopsisSection({
  state,
  groupTitle,
  synopsis,
  events,
}: {
  state: BookDetailsState
  groupTitle: string
  synopsis: string | null
  events: BookDetailsEvents
}) {
  const { bookDetails: strings } = useMessages()
  const headingId = useId()
  const textId = useId()
  return (
    <section aria-labelledby={headingId} className="flex flex-col gap-2">
      <div className="flex items-center justify-between gap-2">
        <h2 id={headingId} className="text-sm font-medium text-muted-foreground">
          {strings.synopsis}
        </h2>
        {groupTitle && <Badge variant="secondary">{groupTitle}</Badge>}
      </div>
      <Card className="items-start gap-2 p-4">
        <p id={textId} className={cn('text-muted-foreground', !state.isSynopsisExpanded && 'line-clamp-4')}>
          {synopsis}
        </p>
        <Button
          variant="link"
          className="h-auto p-0"
          aria-expanded={state.isSynopsisExpanded}
          aria-controls={textId}
          onClick={() => {
            events.handleToggleSynopsis()
          }}
        >
          {state.isSynopsisExpanded ? strings.showLess : strings.showMore}
        </Button>
      </Card>
    </section>
  )
}

function ChapterCell({ chapter, events }: { chapter: BookChapter; events: BookDetailsEvents }) {
  const { bookDetails: strings } = useMessages()
  const status = chapter.isRead ? strings.chapterRead : strings.chapterUnread
  return (
    <button
      type="button"
      aria-label={`${String(chapter.number)}, ${status}`}
      className={cn(
        'relative flex aspect-square items-center justify-center rounded-xl font-medium tabular-nums transition-colors outline-none focus-visible:ring-[3px] focus-visible:ring-ring/50',
        chapter.isRead ? 'bg-primary/15 text-primary hover:bg-primary/25' : 'bg-secondary hover:bg-secondary/70',
      )}
      onClick={() => {
        events.handleChapterClick(chapter.number)
      }}
    >
      {chapter.number}
      {chapter.isRead && <Check aria-hidden className="absolute top-1 right-1 size-3" strokeWidth={3} />}
    </button>
  )
}

function ChaptersSection({ state, events }: { state: BookDetailsState; events: BookDetailsEvents }) {
  const { bookDetails: strings } = useMessages()
  const headingId = useId()
  return (
    <section aria-labelledby={headingId} className="flex flex-col gap-2">
      <div className="flex items-center justify-between gap-2">
        <h2 id={headingId} className="text-sm font-medium text-muted-foreground">
          {strings.chapters}
        </h2>
        <Button
          variant="ghost"
          size="sm"
          className="text-primary hover:text-primary"
          onClick={() => {
            events.handleToggleAllChapters()
          }}
        >
          {state.areAllChaptersRead ? strings.markAllAsUnread : strings.markAllAsRead}
        </Button>
      </div>
      <Card className="grid grid-cols-[repeat(auto-fill,minmax(3rem,1fr))] gap-2 p-4">
        {state.chapters.map((chapter) => (
          <ChapterCell key={chapter.number} chapter={chapter} events={events} />
        ))}
      </Card>
    </section>
  )
}

/** A book: its reading progress, its synopsis and group, and its chapters, each opening the reader. */
export function BookDetailsContent({ state, bookName, groupTitle, synopsis, events }: Props) {
  const { bookDetails: strings } = useMessages()
  // Why: back pops the route once it lands, so a second click meanwhile would pop the screen below too.
  const once = useOnce()
  const favorite = state && (
    <Button
      variant="ghost"
      size="icon"
      aria-label={strings.favorite}
      aria-pressed={state.isFavorite}
      onClick={() => {
        events.handleToggleFavorite()
      }}
    >
      <Heart aria-hidden className={cn(state.isFavorite && 'fill-pink-500 text-pink-500')} />
    </Button>
  )
  return (
    <>
      <ScreenHeader
        title={bookName}
        backLabel={strings.back}
        onBack={() => {
          once(() => {
            events.handleBack()
          })
        }}
        actions={favorite}
      />
      {state ? (
        <main className="mx-auto flex max-w-3xl flex-col gap-6 px-4 py-6">
          <ProgressSection state={state} />
          <SynopsisSection state={state} groupTitle={groupTitle} synopsis={synopsis} events={events} />
          <ChaptersSection state={state} events={events} />
        </main>
      ) : (
        <LoadingState />
      )}
    </>
  )
}
