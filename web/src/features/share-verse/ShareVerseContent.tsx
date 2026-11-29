import { Image, TextQuote, type LucideIcon } from 'lucide-react'

import { RootSnackbarHost } from '@/components/RootSnackbar'
import { SheetDialog } from '@/components/SheetDialog'
import { useMessages } from '@/i18n/I18nProvider'
import { useOnce } from '@/lib/useOnce'
import type { ShareVerseEvents, ShareVerseState } from './model'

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

/**
 * The share sheet: the passage's reference and its two ways to share, as text (through the browser's share sheet, or
 * copied where it has none) or as an image, which opens the image composer through the back stack. Both wait for the
 * passage to load. The copy's notice shows on the app's snackbar, inside the sheet while it is open.
 */
export function ShareVerseContent({ state, events }: { state: ShareVerseState | null; events: ShareVerseEvents }) {
  const { shareVerse: strings, preferences } = useMessages()
  const once = useOnce()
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
      <div className="flex flex-col gap-2">
        {state && state.reference !== '' && <p className="text-sm font-medium text-primary">{state.reference}</p>}
        <ShareOption
          icon={TextQuote}
          title={strings.asText}
          description={strings.asTextDescription}
          isEnabled={isReady}
          onClick={() => {
            events.handleShareAsTextClick()
          }}
        />
        <ShareOption
          icon={Image}
          title={strings.asImage}
          description={strings.asImageDescription}
          isEnabled={isReady}
          onClick={() => {
            events.handleShareAsImageClick()
          }}
        />
      </div>
      <RootSnackbarHost />
    </SheetDialog>
  )
}
