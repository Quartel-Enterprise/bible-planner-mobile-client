import { Image, TextQuote, type LucideIcon } from 'lucide-react'
import { useEffect, useRef, type RefObject } from 'react'

import { RootSnackbarHost, useRootSnackbar } from '@/components/RootSnackbar'
import { SheetDialog } from '@/components/SheetDialog'
import { useMessages } from '@/i18n/I18nProvider'
import { useOnce } from '@/lib/useOnce'
import type { ShareVerseEvents, ShareVerseState } from './model'
import { shareText } from './sharing'
import { textShareMessage } from './useShareVerseActions'

function ShareOption({
  icon: Icon,
  title,
  description,
  isEnabled,
  onClick,
}: {
  icon: LucideIcon
  title: string
  description: string
  isEnabled: boolean
  onClick: () => void
}) {
  return (
    <button
      type="button"
      disabled={!isEnabled}
      onClick={onClick}
      className="flex w-full items-center gap-3 rounded-2xl bg-muted/60 p-3 text-left outline-none hover:bg-muted focus-visible:ring-[3px] focus-visible:ring-ring/50 disabled:pointer-events-none disabled:opacity-50"
    >
      <span className="flex size-11 shrink-0 items-center justify-center rounded-xl bg-primary/15 text-primary">
        <Icon aria-hidden className="size-6" />
      </span>
      <span className="flex flex-col gap-0.5">
        <span className="text-sm font-medium">{title}</span>
        <span className="text-xs text-muted-foreground">{description}</span>
      </span>
    </button>
  )
}

/*
 * Why: the composer opens through the ViewModel's navigation, a moment after the click, so a double click would open two.
 * The guard takes the first click and lets clicks through again once focus comes back into the sheet, which is where
 * the composer hands it back as it closes. A click focuses the button before it lands, so a fresh click also resets it,
 * while the second click of a double click (the button already focused) doesn't.
 */
function useOpenGuard(anchor: RefObject<HTMLElement | null>): (open: () => void) => void {
  const isOpening = useRef(false)
  useEffect(() => {
    const onFocusIn = (event: FocusEvent) => {
      const sheet = anchor.current?.closest('[role="dialog"]')
      if (sheet && event.target instanceof Node && sheet.contains(event.target)) isOpening.current = false
    }
    document.addEventListener('focusin', onFocusIn)
    return () => {
      document.removeEventListener('focusin', onFocusIn)
    }
  }, [anchor])
  return (open) => {
    if (isOpening.current) return
    isOpening.current = true
    open()
  }
}

/**
 * The share sheet: the passage's reference and its two ways to share, as text (through the browser's share sheet, or
 * copied where it has none) or as an image, which opens the image composer through the back stack. Both wait for the
 * passage to load. The text is shared from the click itself, as Safari requires, and the ViewModel is told after; the
 * copy's notice, or the failure when neither worked, shows on the app's snackbar, inside the sheet while it is open.
 */
export function ShareVerseContent({ state, events }: { state: ShareVerseState | null; events: ShareVerseEvents }) {
  const { shareVerse: strings, preferences } = useMessages()
  const once = useOnce()
  const showMessage = useRootSnackbar()
  const optionsRef = useRef<HTMLDivElement>(null)
  const guardOpen = useOpenGuard(optionsRef)
  const isReady = state?.isReady === true
  return (
    <SheetDialog
      title={strings.title}
      doneLabel={preferences.done}
      onDismiss={() => {
        once(() => {
          events.handleDismiss()
        })
      }}
    >
      <div ref={optionsRef} className="flex flex-col gap-2">
        {state && state.reference !== '' && <p className="text-sm font-medium text-primary">{state.reference}</p>}
        <ShareOption
          icon={TextQuote}
          title={strings.asText}
          description={strings.asTextDescription}
          isEnabled={isReady}
          onClick={() => {
            if (!state) return
            const outcome = shareText(state.shareText)
            events.handleShareAsTextClick()
            void outcome.then((result) => {
              const message = textShareMessage(result, strings)
              if (message !== null) showMessage(message)
            })
          }}
        />
        <ShareOption
          icon={Image}
          title={strings.asImage}
          description={strings.asImageDescription}
          isEnabled={isReady}
          onClick={() => {
            guardOpen(() => {
              events.handleShareAsImageClick()
            })
          }}
        />
      </div>
      <RootSnackbarHost />
    </SheetDialog>
  )
}
