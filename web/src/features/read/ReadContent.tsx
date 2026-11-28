import { ChevronLeft, ChevronRight, Download, LoaderCircle, Play, Sparkles, Type } from 'lucide-react'
import { useEffect, useRef } from 'react'

import { LoadingState } from '@/components/LoadingState'
import { ScreenHeader } from '@/components/ScreenHeader'
import { Button } from '@/components/ui/button'
import { Progress } from '@/components/ui/progress'
import { useLocale, useMessages } from '@/i18n/I18nProvider'
import { bookName } from '@/lib/format'
import { useIsTopScreen } from '@/navigation/screenVisibility'
import { ChapterSection, ReadStatusButton } from './ChapterSection'
import { chapterKey, chapterTitle, downloadButtonText, downloadStatusText } from './format'
import { displayFont, loadReaderFont } from './readerFonts'
import { useEdgeReached, usePrependAnchor, useVerseFocus, useVisibleChapterKey } from './useReaderScroll'
import type { BookNames, ReadEvents, ReadMissingChapter, ReadState } from './model'

function ErrorContent({ state, bookNames, events }: { state: ReadState; bookNames: BookNames; events: ReadEvents }) {
  const { read: strings } = useMessages()
  const locale = useLocale()
  const missing = state.missingChapter
  if (!missing) {
    return (
      <div className="flex flex-col items-center gap-3 py-16 text-center">
        <p>{strings.unknownError}</p>
        <Button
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
      onClick={() => {
        events.handleDownloadClick()
      }}
    >
      {missing.downloadStatus === 'paused' ? <Play aria-hidden /> : <Download aria-hidden />}
      {text}
    </Button>
  )
}

function HeaderActions({
  state,
  visibleIndex,
  events,
}: {
  state: ReadState
  visibleIndex: number
  events: ReadEvents
}) {
  const { read: strings } = useMessages()
  return (
    <>
      <Button
        variant="ghost"
        size="icon"
        aria-label={strings.readerAppearance}
        onClick={() => {
          events.handleAppearanceClick()
        }}
      >
        <Type aria-hidden />
      </Button>
      <Button
        variant="ghost"
        size="icon"
        aria-label={strings.chapterStudy}
        aria-busy={state.isOpeningChapterStudy}
        disabled={state.isOpeningChapterStudy || visibleIndex < 0}
        onClick={() => {
          events.handleChapterStudyClick(visibleIndex, false)
        }}
      >
        {state.isOpeningChapterStudy ? <LoaderCircle aria-hidden className="animate-spin" /> : <Sparkles aria-hidden />}
      </Button>
      <Button
        variant="ghost"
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
    </>
  )
}

function BottomBar({ state, bookNames, events }: { state: ReadState; bookNames: BookNames; events: ReadEvents }) {
  const { read: strings } = useMessages()
  const { previous, next } = state
  return (
    <nav className="sticky bottom-0 z-10 border-t bg-background/90 backdrop-blur">
      <div className="mx-auto flex max-w-3xl items-center justify-between gap-2 px-4 py-2">
        <Button
          variant="ghost"
          size="icon"
          aria-label={
            previous
              ? `${strings.previousChapter}, ${chapterTitle(previous, bookNames, strings)}`
              : strings.previousChapter
          }
          disabled={!previous}
          onClick={() => {
            events.handlePreviousClick()
          }}
        >
          <ChevronLeft aria-hidden />
        </Button>
        <ReadStatusButton
          isRead={state.isChapterRead}
          onClick={() => {
            events.handleReadToggle()
          }}
        />
        <Button
          variant="ghost"
          size="icon"
          aria-label={next ? `${strings.nextChapter}, ${chapterTitle(next, bookNames, strings)}` : strings.nextChapter}
          disabled={!next}
          onClick={() => {
            events.handleNextClick()
          }}
        >
          <ChevronRight aria-hidden />
        </Button>
      </div>
    </nav>
  )
}

function EdgeLoading({ isLoading }: { isLoading: boolean }) {
  const { loading } = useMessages()
  if (!isLoading) return null
  return (
    <p role="status" className="flex justify-center py-8 text-muted-foreground">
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
 * A Bible chapter, or several in vertical reading: the text with its highlights and notes, the chapter's read state and
 * the way to the chapters around it. It only draws the state and sends events; ReadScreen connects it to the shared
 * ViewModel, which navigates.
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

  const routeIndex = chapters.findIndex(
    (chapter) => chapter.bookId === state.bookId && chapter.chapterNumber === state.chapterNumber,
  )
  const observedKey = useVisibleChapterKey(rootRef, chaptersKey)
  const observedIndex = observedKey === null ? -1 : chapters.findIndex((chapter) => chapterKey(chapter) === observedKey)
  const visibleIndex = observedIndex >= 0 ? observedIndex : routeIndex
  const visibleChapter = (visibleIndex >= 0 ? chapters[visibleIndex] : undefined) ?? state

  useEffect(() => {
    if (visibleIndex >= 0) events.handleVisibleChapterChange(visibleIndex)
  }, [events, visibleIndex, chaptersKey])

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

  return (
    <div className="flex min-h-svh flex-col">
      <ScreenHeader
        title={chapterTitle(visibleChapter, bookNames, strings.read)}
        backLabel={strings.read.back}
        onBack={() => {
          events.handleBackClick()
        }}
        actions={<HeaderActions state={state} visibleIndex={visibleIndex} events={events} />}
      />
      {/* Why: vertical reading keeps the text in place itself when a chapter is added above it. */}
      <main ref={rootRef} className="mx-auto w-full max-w-2xl flex-1 px-5 pb-10 [overflow-anchor:none]">
        {state.content === 'success' ? (
          <>
            <div ref={startRef} aria-hidden />
            <EdgeLoading isLoading={state.isLoadingPreviousChapter} />
            {chapters.map((chapter, chapterIndex) => (
              <ChapterSection
                key={chapterKey(chapter)}
                chapter={chapter}
                chapterIndex={chapterIndex}
                settings={settings}
                bookNames={bookNames}
                flashingVerses={flashingVerses}
                events={events}
              />
            ))}
            <EdgeLoading isLoading={state.isLoadingNextChapter} />
            <div ref={endRef} aria-hidden />
          </>
        ) : state.content === 'loading' ? (
          <LoadingState />
        ) : (
          <ErrorContent state={state} bookNames={bookNames} events={events} />
        )}
      </main>
      {!isVertical && <BottomBar state={state} bookNames={bookNames} events={events} />}
    </div>
  )
}
