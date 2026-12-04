import { ArrowLeft, Check, Heart, X } from 'lucide-react'
import { useId, useState } from 'react'

import { LoadingState } from '@/components/LoadingState'
import { SkeletonBlock } from '@/components/SkeletonBlock'
import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
} from '@/components/ui/alert-dialog'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card } from '@/components/ui/card'
import { Progress } from '@/components/ui/progress'
import { useLocale, useMessages } from '@/i18n/I18nProvider'
import { useOnce } from '@/lib/useOnce'
import { cn } from '@/lib/utils'
import { useDismissWhenCovered } from '@/navigation/screenVisibility'
import { BOOK_TITLE_ID, type BookChapter, type BookDetailsEvents, type BookDetailsState } from './model'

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
    state.readPercentage / 100,
  )
  return (
    <section aria-labelledby={headingId} className="flex flex-col gap-2">
      <h2 id={headingId} className="text-base leading-6 font-semibold">
        {strings.readingProgress}
      </h2>
      <Card className="gap-3 p-4">
        <div className="flex items-baseline justify-between gap-3 tabular-nums">
          <p className="text-lg leading-7 font-semibold">
            {strings.readCount(state.readChaptersCount, state.totalChaptersCount)}
          </p>
          <p className="text-2xl leading-8 font-bold text-primary">{percentage}</p>
        </div>
        <Progress aria-label={strings.readingProgress} value={state.progress * 100} />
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
      <div className="flex min-h-8 items-center justify-between gap-3">
        <h2 id={headingId} className="text-base leading-6 font-semibold">
          {strings.synopsis}
        </h2>
        {groupTitle && <Badge variant="secondary">{groupTitle}</Badge>}
      </div>
      <Card className="items-start gap-1 p-4">
        <p
          id={textId}
          className={cn('text-sm leading-[22px] text-muted-foreground', !state.isSynopsisExpanded && 'line-clamp-4')}
        >
          {synopsis}
        </p>
        <Button
          variant="link"
          className="h-8 p-0"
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
        'relative flex aspect-square items-center justify-center rounded-xl text-sm font-medium tabular-nums transition-colors outline-none focus-visible:ring-[3px] focus-visible:ring-ring/50',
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

/*
 * Why: marking every chapter as read is one click, but the way back loses what was read, chapter by chapter, so only
 * unmarking asks first. The question closes if the book stops being complete meanwhile (a chapter unmarked on another
 * device), since the button would then mark the chapters instead.
 */
function ChaptersSection({
  state,
  bookName,
  events,
}: {
  state: BookDetailsState
  bookName: string
  events: BookDetailsEvents
}) {
  const { bookDetails: strings } = useMessages()
  const headingId = useId()
  const [isAsking, setIsAsking] = useState(false)
  // Why: reset while rendering, so a question the book's change closed doesn't open again once the book is complete.
  const [wasComplete, setWasComplete] = useState(state.areAllChaptersRead)
  if (wasComplete !== state.areAllChaptersRead) {
    setWasComplete(state.areAllChaptersRead)
    if (!state.areAllChaptersRead) setIsAsking(false)
  }
  const isAskingShown = useDismissWhenCovered(isAsking && state.areAllChaptersRead, () => {
    setIsAsking(false)
  })
  return (
    <section aria-labelledby={headingId} className="flex flex-col gap-2">
      <div className="flex min-h-8 items-center justify-between gap-3">
        <h2 id={headingId} className="text-base leading-6 font-semibold">
          {strings.chapters}
        </h2>
        <Button
          variant="link"
          className="h-8 px-0"
          onClick={() => {
            if (state.areAllChaptersRead) setIsAsking(true)
            else events.handleToggleAllChapters()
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
      <AlertDialog open={isAskingShown} onOpenChange={setIsAsking}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>{strings.unmarkAllTitle}</AlertDialogTitle>
            <AlertDialogDescription>
              {strings.unmarkAllMessage(state.totalChaptersCount, bookName || state.bookId)}
            </AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel>{strings.unmarkAllCancel}</AlertDialogCancel>
            <AlertDialogAction
              className="bg-destructive text-white hover:bg-destructive/90"
              onClick={() => {
                // Why: the event toggles, so a second click during the exit animation would mark the chapters again.
                if (!isAskingShown) return
                setIsAsking(false)
                events.handleToggleAllChapters()
              }}
            >
              {strings.unmarkAllConfirm}
            </AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </section>
  )
}

/** The book while it loads: its progress, synopsis and chapters as shapes. */
function BookDetailsSkeleton() {
  return (
    <>
      <LoadingState isVisuallyHidden />
      <SkeletonBlock className="h-[108px]" />
      <SkeletonBlock className="h-[180px]" />
      <SkeletonBlock className="h-[240px]" />
    </>
  )
}

/**
 * A book: its reading progress, its synopsis and group, and its chapters, each opening the reader. The main screen
 * draws it inside its frame: in the tab's place on a phone or a tablet, under a bar with the way back, and beside the
 * books on the desktop, where it is a panel with a close button instead.
 */
export function BookDetailsContent({ state, bookName, groupTitle, synopsis, events }: Props) {
  const { bookDetails: strings } = useMessages()
  // Why: back pops the route once it lands, so a second click meanwhile would pop the screen below too.
  const once = useOnce()
  const close = () => {
    once(() => {
      events.handleBack()
    })
  }
  return (
    <>
      {/* Why: the bar spans the frame, so it undoes the padding the main screen gives its tab (4, or 6 on a tablet). */}
      <header className="sticky top-0 z-10 -mx-4 -mt-4 mb-4 flex h-14 items-center gap-2 border-b bg-background/90 px-2 backdrop-blur md:-mx-6 md:-mt-6 md:mb-6 md:px-4 lg:static lg:m-0 lg:mb-5 lg:h-auto lg:border-b-0 lg:bg-transparent lg:px-0 lg:backdrop-blur-none">
        <Button variant="ghost" size="icon" className="lg:hidden" aria-label={strings.back} onClick={close}>
          <ArrowLeft aria-hidden />
        </Button>
        <h1
          id={BOOK_TITLE_ID}
          className="min-w-0 flex-1 truncate text-lg font-semibold lg:text-2xl lg:leading-8 lg:tracking-tight"
        >
          {bookName}
        </h1>
        {state && (
          <Button
            variant="ghost"
            size="icon"
            aria-label={strings.favorite}
            aria-pressed={state.isFavorite}
            onClick={() => {
              events.handleToggleFavorite()
            }}
          >
            <Heart aria-hidden className={cn(state.isFavorite ? 'fill-current text-primary' : 'text-muted-foreground')} />
          </Button>
        )}
        <Button variant="ghost" size="icon" className="max-lg:hidden" aria-label={strings.close} onClick={close}>
          <X aria-hidden />
        </Button>
      </header>
      <div className="mx-auto flex max-w-3xl flex-col gap-6">
        {state ? (
          <>
            <ProgressSection state={state} />
            <SynopsisSection state={state} groupTitle={groupTitle} synopsis={synopsis} events={events} />
            <ChaptersSection state={state} bookName={bookName} events={events} />
          </>
        ) : (
          <BookDetailsSkeleton />
        )}
      </div>
    </>
  )
}
