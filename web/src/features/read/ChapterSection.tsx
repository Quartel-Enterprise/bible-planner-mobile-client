import { ChevronRight, CircleCheck, NotebookPen, Sparkles } from 'lucide-react'
import type { CSSProperties } from 'react'

import { Button } from '@/components/ui/button'
import { useLocale, useMessages } from '@/i18n/I18nProvider'
import { bookName } from '@/lib/format'
import { cn } from '@/lib/utils'
import { chapterKey, chapterTitle, highlightBackground, verseElementId } from './format'
import { displayFont, readerFontFamily } from './readerFonts'
import type { BookNames, ReadChapter, ReadEvents, ReadVerse, ReaderSettings } from './model'

/** The chapter's read button: "Mark as Read" until it is read, then a pressed "Read" that marks it unread. */
export function ReadStatusButton({ isRead, onClick }: { isRead: boolean; onClick: () => void }) {
  const { read: strings } = useMessages()
  return (
    <Button
      variant={isRead ? 'secondary' : 'default'}
      aria-pressed={isRead}
      title={isRead ? strings.markAsUnreadHint : undefined}
      className="rounded-full px-5"
      onClick={onClick}
    >
      {isRead && <CircleCheck aria-hidden />}
      {isRead ? strings.statusRead : strings.markAsRead}
    </Button>
  )
}

function ChapterHeader({ chapter, bookNames }: { chapter: ReadChapter; bookNames: BookNames }) {
  const { read: strings } = useMessages()
  const locale = useLocale()
  return (
    <h2
      data-chapter-header
      className="flex flex-col items-center gap-1 py-8 text-center"
      style={{ fontFamily: readerFontFamily(displayFont) }}
    >
      <span className="sr-only">{chapterTitle(chapter, bookNames, strings)}</span>
      <span aria-hidden className="text-sm tracking-[0.2em] text-muted-foreground uppercase">
        {bookName(chapter.bookId, bookNames).toLocaleUpperCase(locale)}
      </span>
      <span aria-hidden className="text-6xl leading-none">
        {chapter.chapterNumber.toLocaleString(locale)}
      </span>
    </h2>
  )
}

interface VerseProps {
  chapter: ReadChapter
  verse: ReadVerse
  verseIndex: number
  chapterIndex: number
  settings: ReaderSettings
  isFlashing: boolean
  events: ReadEvents
}

function VerseRow({ chapter, verse, verseIndex, chapterIndex, settings, isFlashing, events }: VerseProps) {
  const { read: strings } = useMessages()
  const background = verse.highlight ? highlightBackground(verse.highlight) : null
  return (
    <div id={verseElementId(chapter, verse.number)} className="scroll-mt-20">
      {verse.heading && (
        <h3 className="pt-5 pb-0.5 text-[0.94em] font-semibold text-muted-foreground italic">{verse.heading}</h3>
      )}
      <p className={cn('rounded-lg py-1.5 transition-colors duration-700', isFlashing && 'bg-primary/20 duration-300')}>
        <sup className="mr-1 text-[0.68em] font-semibold text-muted-foreground tabular-nums">{verse.number}</sup>
        <span style={background ? { backgroundColor: background } : undefined} className="rounded-sm">
          {verse.text}
        </span>
        {background && <span className="sr-only"> ({strings.highlighted})</span>}
        {settings.isNoteIconEnabled && verse.hasNoteIcon && (
          <Button
            variant="ghost"
            size="icon"
            aria-label={strings.openNote}
            className="ml-1 size-7 align-middle text-primary hover:text-primary"
            onClick={() => {
              events.handleNoteClick(chapterIndex, verseIndex)
            }}
          >
            <NotebookPen aria-hidden />
          </Button>
        )}
      </p>
    </div>
  )
}

function StudyCard({ label, onClick }: { label: string | null; onClick: () => void }) {
  const { read: strings } = useMessages()
  return (
    <button
      type="button"
      onClick={onClick}
      className="mt-8 flex w-full items-center gap-3 rounded-2xl border border-primary/30 bg-card p-4 text-left text-card-foreground transition-colors outline-none hover:bg-accent/50 focus-visible:ring-[3px] focus-visible:ring-ring/50"
    >
      <span
        aria-hidden
        className="flex size-11 shrink-0 items-center justify-center rounded-xl bg-primary/15 text-primary"
      >
        <Sparkles className="size-5" />
      </span>
      <span className="flex min-w-0 flex-1 flex-col font-sans">
        <span className="text-sm font-semibold">{strings.studyCardTitle}</span>
        <span className="text-sm text-muted-foreground">
          {label ? strings.studyCardSubtitleWithChapter(label) : strings.studyCardSubtitle}
        </span>
      </span>
      <ChevronRight aria-hidden className="size-4 shrink-0 text-muted-foreground" />
    </button>
  )
}

interface Props {
  chapter: ReadChapter
  chapterIndex: number
  settings: ReaderSettings
  bookNames: BookNames
  /** The verses a note or study link focused, which flash for a moment. */
  flashingVerses: ReadonlySet<string>
  events: ReadEvents
}

/**
 * One chapter of the text: its header, its verses and how it ends, with the AI study and, in vertical reading, where
 * there is no bottom bar, its own read button.
 */
export function ChapterSection({ chapter, chapterIndex, settings, bookNames, flashingVerses, events }: Props) {
  const { read: strings } = useMessages()
  const textStyle: CSSProperties = {
    fontFamily: readerFontFamily(settings.font),
    fontSize: `${String(settings.fontSize)}px`,
    lineHeight: 1.75,
  }
  return (
    <section data-chapter-key={chapterKey(chapter)} aria-label={chapterTitle(chapter, bookNames, strings)}>
      <ChapterHeader chapter={chapter} bookNames={bookNames} />
      <div style={textStyle}>
        {chapter.verses.map((verse, verseIndex) => (
          <VerseRow
            key={verse.number}
            chapter={chapter}
            verse={verse}
            verseIndex={verseIndex}
            chapterIndex={chapterIndex}
            settings={settings}
            isFlashing={flashingVerses.has(verseElementId(chapter, verse.number))}
            events={events}
          />
        ))}
      </div>
      <StudyCard
        label={settings.isVerticalReadingEnabled ? chapterTitle(chapter, bookNames, strings) : null}
        onClick={() => {
          events.handleChapterStudyClick(chapterIndex, true)
        }}
      />
      {settings.isVerticalReadingEnabled && (
        <div className="flex justify-center py-6">
          <ReadStatusButton
            isRead={chapter.isRead}
            onClick={() => {
              events.handleChapterReadToggle(chapterIndex)
            }}
          />
        </div>
      )}
    </section>
  )
}
