import { ChevronLeft, ChevronRight, Download, LoaderCircle, Play, Sparkles } from 'lucide-react'
import { useEffect, useRef } from 'react'

import { FrameHeader } from '@/components/FrameHeader'
import { LoadingState } from '@/components/LoadingState'
import { ScreenBreadcrumb } from '@/components/ScreenBreadcrumb'
import { SkeletonBlock } from '@/components/SkeletonBlock'
import { Button } from '@/components/ui/button'
import { Progress } from '@/components/ui/progress'
import { useLocale, useMessages } from '@/i18n/I18nProvider'
import { bookName } from '@/lib/format'
import { useElementSizeVariable } from '@/lib/useElementSizeVariable'
import { cn } from '@/lib/utils'
import { useScreenLabel } from '@/navigation/screenPath'
import { useIsTopScreen } from '@/navigation/screenVisibility'
import { ChapterSection, ReadStatusButton } from './ChapterSection'
import { chapterKey, chapterTitle, downloadButtonText, downloadStatusText, studyBadgeText } from './format'
import { displayFont, loadReaderFont } from './readerFonts'
import { ReadMoreOptionsMenu } from './ReadMoreOptionsMenu'
import { useEdgeReached, usePrependAnchor, useVerseFocus, useVisibleChapterKey } from './useReaderScroll'
import type { BookNames, ReadChapter, ReadChapterLink, ReadEvents, ReadMissingChapter, ReadState } from './model'

function ErrorContent({ state, bookNames, events }: { state: ReadState; bookNames: BookNames; events: ReadEvents }) {
  const { read: strings } = useMessages()
  const locale = useLocale()
  const missing = state.missingChapter
  if (!missing) {
    return (
      <div className="flex flex-col items-center gap-3 py-16 text-center">
        <p>{strings.unknownError}</p>
        <Button
          variant="outline"
          onClick={() => {
            events.handleRetryClick()
          }}
        >
          {strings.retry}
        </Button>
      </div>
    )
  }
  return (
    <div className="flex flex-col items-center gap-3 py-16 text-center">
      <p>{strings.chapterNotDownloaded(bookName(state.bookId, bookNames), state.chapterNumber, missing.versionName)}</p>
      <DownloadProgress missing={missing} />
      <DownloadButton missing={missing} text={downloadButtonText(missing, strings, locale)} events={events} />
      <Button
        variant="ghost"
        onClick={() => {
          events.handleBibleVersionClick()
        }}
      >
        {strings.manageBibleVersions}
      </Button>
    </div>
  )
}

function DownloadProgress({ missing }: { missing: ReadMissingChapter }) {
  const { read: strings } = useMessages()
  const locale = useLocale()
  const status = downloadStatusText(missing, strings, locale)
  if (status === null) return null
  return (
    <div className="flex w-full max-w-xs flex-col items-center gap-1">
      <Progress value={missing.progress * 100} aria-label={status} />
      <p className="text-xs text-muted-foreground">{status}</p>
    </div>
  )
}

function DownloadButton({
  missing,
  text,
  events,
}: {
  missing: ReadMissingChapter
  text: string | null
  events: ReadEvents
}) {
  if (text === null) return null
  return (
    <Button
      variant="outline"
      onClick={() => {
        events.handleDownloadClick()
      }}
    >
      {missing.downloadStatus === 'paused' ? <Play aria-hidden /> : <Download aria-hidden />}
      {text}
    </Button>
  )
}

/*
 * Why: what acts on the chapter, drawn twice: a row over the text from the tablet up, which stays under the breadcrumb
 * as the text scrolls, and a bar at the phone's bottom, where the thumb is. The read button is the reader's only
 * filled one. Vertical reading leaves it out, since each chapter then ends with its own, and the study acts on the
 * chapter at the top of the text.
 */
function ReaderActions({
  state,
  visibleChapter,
  events,
  isPhoneBar,
}: {
  state: ReadState
  visibleChapter: ReadChapter | undefined
  events: ReadEvents
  isPhoneBar: boolean
}) {
  const { read: strings } = useMessages()
  // Why: the snackbar stands on the phone's bar instead of covering it; hidden (wider, or under another screen), it
  // measures 0.
  const phoneBarRef = useElementSizeVariable<HTMLDivElement>('--reader-bar-height')
  const readButton = !state.settings.isVerticalReadingEnabled && (
    <ReadStatusButton
      isRead={state.isChapterRead}
      className={cn(isPhoneBar && 'min-w-0 flex-1')}
      onClick={() => {
        events.handleReadToggle()
      }}
    />
  )
  /*
   * Why: the study is the reader's second action, so its button is tonal: a light tint of the primary with the primary
   * as its text, above the outlined controls and below "Mark as Read", the only filled button, so the two don't
   * compete. Once the chapter is read that button turns into the gray, pressed "Read", a state rather than an action,
   * and the study is what stands out next. The tint is given here, over the secondary variant, rather than as a
   * variant of its own, since the design system keeps shadcn/ui's components as they come.
   */
  const studyButton = (
    <Button
      variant="secondary"
      className="bg-primary/12 text-primary shadow-none hover:bg-primary/20"
      size={isPhoneBar ? 'icon' : 'default'}
      aria-label={isPhoneBar ? strings.chapterStudy : undefined}
      aria-busy={state.isOpeningChapterStudy}
      disabled={state.isOpeningChapterStudy || !visibleChapter}
      onClick={() => {
        if (visibleChapter) events.handleChapterStudyClick(visibleChapter.bookId, visibleChapter.chapterNumber, false)
      }}
    >
      {state.isOpeningChapterStudy ? <LoaderCircle aria-hidden className="animate-spin" /> : <Sparkles aria-hidden />}
      {!isPhoneBar && strings.chapterStudy}
    </Button>
  )
  const versionButton = (
    <Button
      variant="outline"
      aria-label={
        state.versionAbbreviation
          ? `${strings.changeBibleVersion}, ${state.versionAbbreviation}`
          : strings.changeBibleVersion
      }
      onClick={() => {
        events.handleBibleVersionClick()
      }}
    >
      {state.versionAbbreviation ?? <LoaderCircle aria-hidden className="animate-spin" />}
    </Button>
  )
  const appearanceButton = (
    <Button
      variant="outline"
      size="icon"
      aria-label={strings.readerAppearance}
      onClick={() => {
        events.handleAppearanceClick()
      }}
    >
      <span aria-hidden>Aa</span>
    </Button>
  )
  if (isPhoneBar) {
    return (
      <div
        ref={phoneBarRef}
        role="toolbar"
        aria-label={strings.actions}
        className="sticky bottom-0 z-10 flex gap-2 border-t bg-background px-4 py-3 md:hidden"
      >
        {appearanceButton}
        {versionButton}
        {readButton || <span className="flex-1" />}
        {studyButton}
      </div>
    )
  }
  return (
    <div
      role="toolbar"
      aria-label={strings.actions}
      className="sticky top-(--header-height,0px) z-[5] flex flex-wrap justify-center gap-2 bg-background/90 py-3 backdrop-blur max-md:hidden"
    >
      {readButton}
      {studyButton}
      {versionButton}
      {appearanceButton}
    </div>
  )
}

function ChapterLinkButton({
  label,
  chapter,
  bookNames,
  isNext,
  onClick,
}: {
  label: string
  chapter: ReadChapterLink
  bookNames: BookNames
  isNext: boolean
  onClick: () => void
}) {
  const { read: strings } = useMessages()
  const title = chapterTitle(chapter, bookNames, strings)
  return (
    <Button
      variant="secondary"
      // Why: the two lines read as one name, with a pause between them.
      aria-label={`${label}, ${title}`}
      className={cn(
        'h-auto min-h-12 min-w-0 flex-1 justify-start gap-2.5 rounded-2xl px-3.5 py-1 text-left shadow-none',
        isNext && 'flex-row-reverse text-right',
      )}
      onClick={onClick}
    >
      {isNext ? <ChevronRight aria-hidden /> : <ChevronLeft aria-hidden />}
      <span className="flex min-w-0 flex-col">
        <span className="text-xs leading-4 font-normal text-muted-foreground">{label}</span>
        <span className="truncate text-[15px] leading-5 font-semibold">{title}</span>
      </span>
    </Button>
  )
}

/** The chapters before and after, each named, under the text; where there is none, its place stays empty. */
function ChapterLinks({ state, bookNames, events }: { state: ReadState; bookNames: BookNames; events: ReadEvents }) {
  const { read: strings } = useMessages()
  const { previous, next } = state
  if (!previous && !next) return null
  return (
    <nav aria-label={strings.chapters} className="mt-4 flex gap-3">
      {previous ? (
        <ChapterLinkButton
          label={strings.previousChapter}
          chapter={previous}
          bookNames={bookNames}
          isNext={false}
          onClick={() => {
            events.handlePreviousClick()
          }}
        />
      ) : (
        <span className="flex-1" />
      )}
      {next ? (
        <ChapterLinkButton
          label={strings.nextChapter}
          chapter={next}
          bookNames={bookNames}
          isNext
          onClick={() => {
            events.handleNextClick()
          }}
        />
      ) : (
        <span className="flex-1" />
      )}
    </nav>
  )
}

/** The shapes of a chapter's header and its first verses while the chapter loads. */
function ChapterSkeleton() {
  return (
    <>
      <LoadingState isVisuallyHidden />
      <div className="flex flex-col items-center gap-2 py-8">
        <SkeletonBlock className="h-4 w-24" />
        <SkeletonBlock className="h-14 w-12" />
      </div>
      <div className="flex flex-col gap-3">
        <SkeletonBlock className="h-5 w-full" />
        <SkeletonBlock className="h-5 w-11/12" />
        <SkeletonBlock className="h-5 w-full" />
        <SkeletonBlock className="h-5 w-4/5" />
        <SkeletonBlock className="h-5 w-full" />
        <SkeletonBlock className="h-5 w-2/3" />
      </div>
    </>
  )
}

function EdgeLoading({ isLoading, className }: { isLoading: boolean; className?: string }) {
  const { loading } = useMessages()
  if (!isLoading) return null
  return (
    <p role="status" className={cn('flex justify-center text-muted-foreground', className)}>
      <LoaderCircle aria-hidden className="animate-spin" />
      <span className="sr-only">{loading}</span>
    </p>
  )
}

interface Props {
  state: ReadState
  bookNames: BookNames
  events: ReadEvents
}

/**
 * A Bible chapter, or several in vertical reading, inside the app's frame: where it is, what acts on it (its read
 * state, its study, the Bible version and the text's appearance), the text with its highlights and notes, and the way
 * to the chapters around it. It only draws the state and sends events; ReadScreen connects it to the shared ViewModel,
 * which navigates.
 */
export function ReadContent({ state, bookNames, events }: Props) {
  const strings = useMessages()
  const isTopScreen = useIsTopScreen()
  const rootRef = useRef<HTMLElement>(null)
  const startRef = useRef<HTMLDivElement>(null)
  const endRef = useRef<HTMLDivElement>(null)
  const { chapters, settings } = state
  const isVertical = settings.isVerticalReadingEnabled
  const chaptersKey = chapters.map(chapterKey).join('|')
  const firstChapter = chapters.at(0)

  const observedKey = useVisibleChapterKey(rootRef, chaptersKey)
  const visibleChapter =
    chapters.find((chapter) => chapterKey(chapter) === observedKey) ??
    chapters.find((chapter) => chapterKey(chapter) === chapterKey(state))
  const visibleKey = visibleChapter ? chapterKey(visibleChapter) : null

  // Why: the chapter goes by its key, which stays its own when vertical reading adds chapters above it.
  const visibleRef = useRef(visibleChapter)
  useEffect(() => {
    visibleRef.current = visibleChapter
  })
  useEffect(() => {
    const visible = visibleRef.current
    if (visible) events.handleVisibleChapterChange(visible.bookId, visible.chapterNumber)
  }, [events, visibleKey])

  useEffect(() => {
    loadReaderFont(settings.font)
    loadReaderFont(displayFont)
  }, [settings.font])

  const rememberAnchor = usePrependAnchor(rootRef, firstChapter ? chapterKey(firstChapter) : null)
  useEdgeReached(startRef, isVertical && isTopScreen && chapters.length > 0, chaptersKey, () => {
    rememberAnchor()
    events.handleReachedStart()
  })
  useEdgeReached(endRef, isVertical && isTopScreen && chapters.length > 0, chaptersKey, () => {
    events.handleReachedEnd()
  })
  const flashingVerses = useVerseFocus(state.verseFocus, chapters.length > 0, isTopScreen, () => {
    events.handleVerseFocusShown()
  })

  const title = chapterTitle(visibleChapter ?? state, bookNames, strings.read)
  // Why: going back to where the reader was opened from sends its own back event, and the study opened from it names it.
  useScreenLabel(title, () => {
    events.handleBackClick()
  })

  return (
    // Why: the phone's bar stands at the page's bottom under a short chapter too; wider, the frame sets the height.
    <div className="flex min-h-dvh flex-col md:min-h-0">
      <FrameHeader>
        <ScreenBreadcrumb current={title} />
        <ReadMoreOptionsMenu settings={settings} events={events} />
      </FrameHeader>
      <h1 className="sr-only">{title}</h1>
      {/*
       * Why: vertical reading keeps the text in place itself when a chapter is added above it. The end pads by the verse
       * selection panel's height while it floats over the page's bottom, so the last verses can scroll above it.
       */}
      <main
        ref={rootRef}
        className="mx-auto w-full max-w-[42.5rem] flex-1 px-5 pt-1 pb-[calc(2.5rem+var(--bottom-overlay-height,0px))] [overflow-anchor:none] md:pt-3"
      >
        <ReaderActions state={state} visibleChapter={visibleChapter} events={events} isPhoneBar={false} />
        {state.content === 'success' ? (
          <>
            {/*
             * Why: the status for the chapter before floats over the top padding of the first chapter's header, so it
             * never pushes the text down; usePrependAnchor then keeps the text in place when that chapter arrives.
             */}
            <div ref={startRef} className="relative">
              <EdgeLoading isLoading={state.isLoadingPreviousChapter} className="absolute inset-x-0 top-0 py-1" />
            </div>
            {chapters.map((chapter) => (
              <ChapterSection
                key={chapterKey(chapter)}
                chapter={chapter}
                settings={settings}
                bookNames={bookNames}
                flashingVerses={flashingVerses}
                // Why: as its text, so the memoized chapters only draw again when what their badge says changes.
                studyBadge={studyBadgeText(state.studyBadges, chapter, strings.study)}
                events={events}
              />
            ))}
            {!isVertical && <ChapterLinks state={state} bookNames={bookNames} events={events} />}
            <EdgeLoading isLoading={state.isLoadingNextChapter} className="py-8" />
            <div ref={endRef} aria-hidden />
          </>
        ) : state.content === 'loading' ? (
          <ChapterSkeleton />
        ) : (
          <ErrorContent state={state} bookNames={bookNames} events={events} />
        )}
      </main>
      <ReaderActions state={state} visibleChapter={visibleChapter} events={events} isPhoneBar />
    </div>
  )
}
