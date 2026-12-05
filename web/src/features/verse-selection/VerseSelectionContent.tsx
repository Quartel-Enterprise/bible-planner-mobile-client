import { Bookmark, BookmarkCheck, Copy, NotebookPen, Share2, SquarePen, X, type LucideIcon } from 'lucide-react'
import { useEffect, useRef } from 'react'

import { Button } from '@/components/ui/button'
import { useMessages } from '@/i18n/I18nProvider'
import { bookName } from '@/lib/format'
import { useElementSizeVariable } from '@/lib/useElementSizeVariable'
import { useOnce } from '@/lib/useOnce'
import { cn } from '@/lib/utils'
import { CustomColorPicker } from './CustomColorPicker'
import { HighlightPalette } from './HighlightPalette'
import type { BookNames, VerseSelectionEvents, VerseSelectionState } from './model'

function ActionTile({
  Icon,
  label,
  isPressed,
  onClick,
}: {
  Icon: LucideIcon
  label: string
  /** Set on the toggles (save, note), left out on the plain actions. */
  isPressed?: boolean
  onClick: () => void
}) {
  return (
    <button
      type="button"
      aria-pressed={isPressed}
      className={cn(
        'flex min-h-14 flex-col items-center justify-center gap-1 rounded-xl bg-muted px-1 py-2 text-xs transition-colors outline-none hover:bg-accent focus-visible:ring-[3px] focus-visible:ring-ring/50',
        isPressed && 'text-primary',
      )}
      onClick={onClick}
    >
      <Icon aria-hidden className="size-5" />
      {label}
    </button>
  )
}

function SelectionActions({
  state,
  events,
  onCopyClick,
}: {
  state: VerseSelectionState
  events: VerseSelectionEvents
  onCopyClick?: () => void
}) {
  const strings = useMessages().verseSelection
  return (
    <div className="grid grid-cols-4 gap-2">
      <ActionTile
        Icon={state.isSelectionSaved ? BookmarkCheck : Bookmark}
        label={state.isSelectionSaved ? strings.savedVerses : strings.saveVerses}
        isPressed={state.isSelectionSaved}
        onClick={() => {
          events.handleToggleSavedClick()
        }}
      />
      <ActionTile
        Icon={state.hasNote ? NotebookPen : SquarePen}
        label={state.hasNote ? strings.viewNote : strings.addNote}
        isPressed={state.hasNote}
        onClick={() => {
          events.handleNoteClick()
        }}
      />
      <ActionTile
        Icon={Share2}
        label={strings.share}
        onClick={() => {
          events.handleShareClick()
        }}
      />
      <ActionTile
        Icon={Copy}
        label={strings.copy}
        onClick={() => {
          onCopyClick?.()
          events.handleCopyClick()
        }}
      />
    </div>
  )
}

interface Props {
  state: VerseSelectionState
  bookNames: BookNames
  events: VerseSelectionEvents
  /** Runs in the copy click before the event is sent, so the page can start the clipboard write in the user's gesture. */
  onCopyClick?: () => void
}

/**
 * The verse selection panel: the reference with a close button, the highlight colors, the custom color picker, and the
 * save, note, share and copy actions. Not modal, so the reader keeps taking the clicks that grow the selection: it
 * floats over the page's bottom, which the reader pads by its height, and Escape closes it like its button, wherever the focus is: clicking a verse
 * leaves the focus on the verse, outside the panel.
 */
export function VerseSelectionContent({ state, bookNames, events, onCopyClick }: Props) {
  const strings = useMessages().verseSelection
  const panelRef = useElementSizeVariable<HTMLElement>('--bottom-overlay-height')
  // Why: closing pops the panel's route once it lands, so a second click or Escape meanwhile would pop the reader too.
  const closeOnce = useOnce()
  const close = () => {
    closeOnce(() => {
      events.handleClose()
    })
  }
  const closeRef = useRef(close)
  useEffect(() => {
    closeRef.current = close
  })
  useEffect(() => {
    const onKeyDown = (event: KeyboardEvent) => {
      // Why: a menu or dialog open over the page (a context menu, the note editor) handles its own Escape first.
      if (event.key !== 'Escape' || event.defaultPrevented) return
      event.preventDefault()
      closeRef.current()
    }
    document.addEventListener('keydown', onKeyDown)
    return () => {
      document.removeEventListener('keydown', onKeyDown)
    }
  }, [])
  const title = strings.reference(bookName(state.bookId, bookNames), state.chapterNumber, state.verseNumbers)
  return (
    <section
      ref={panelRef}
      aria-label={title}
      // Why: it starts after --rail-width, so it centers on the text beside the frame's rail, as the snackbar does.
      className="pointer-events-none fixed right-0 bottom-0 left-(--rail-width,0px) z-30 px-2 pb-2 sm:px-4 sm:pb-4"
    >
      <div className="pointer-events-auto mx-auto flex max-h-[70svh] max-w-xl flex-col gap-2.5 overflow-y-auto rounded-3xl border bg-background p-4 shadow-xl duration-200 animate-in fade-in-0 slide-in-from-bottom-4">
        <div className="relative flex min-h-9 items-center justify-center">
          <h2 className="px-10 text-center text-sm font-semibold">{title}</h2>
          <Button variant="ghost" size="icon" aria-label={strings.close} className="absolute right-0" onClick={close}>
            <X aria-hidden />
          </Button>
        </div>
        <HighlightPalette state={state} events={events} />
        {state.customColors.length > 0 && <p className="text-xs text-muted-foreground">{strings.customColorHint}</p>}
        {state.customColorPicker && <CustomColorPicker picker={state.customColorPicker} events={events} />}
        <SelectionActions state={state} events={events} onCopyClick={onCopyClick} />
      </div>
    </section>
  )
}
