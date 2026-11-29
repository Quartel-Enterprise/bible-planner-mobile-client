import { CircleCheck, Crown, LockOpen, Sparkles, X, Zap } from 'lucide-react'
import type { ReactNode } from 'react'

import { Button } from '@/components/ui/button'
import { Dialog, DialogContent, DialogDescription, DialogTitle } from '@/components/ui/dialog'
import { readingLabel } from '@/features/reading-plan/format'
import { useLocale, useMessages } from '@/i18n/I18nProvider'
import type { BookNames } from '@/lib/format'
import { useOnce } from '@/lib/useOnce'
import { useIsTopScreen } from '@/navigation/screenVisibility'
import { ctaTitle, dayLabel, headlineTexts, quotaHint } from './format'
import type { DayReadingCompleteEvents, DayReadingCompleteState, StudyCta } from './model'

interface Props {
  /** null while the day loads. */
  state: DayReadingCompleteState | null
  bookNames: BookNames
  events: DayReadingCompleteEvents
  /** What shows over the sheet, such as its snackbar. */
  children?: ReactNode
}

function CtaIcon({ cta }: { cta: StudyCta }) {
  if (cta.kind !== 'free_exhausted') return <Sparkles aria-hidden />
  return cta.isRewardedUnlockOffered ? <LockOpen aria-hidden /> : <Crown aria-hidden />
}

function Loaded({
  state,
  label,
  events,
  onNeverShow,
}: {
  state: DayReadingCompleteState
  label: string
  events: DayReadingCompleteEvents
  onNeverShow: () => void
}) {
  const { dayReadingComplete: strings, loading } = useMessages()
  const locale = useLocale()
  const day = dayLabel(state, locale)
  const texts = headlineTexts(state, label, day, locale, strings)
  const cta = state.cta
  const hint = cta ? quotaHint(cta, strings) : null
  return (
    <div className="flex flex-col items-center gap-2 text-center">
      <CircleCheck aria-hidden className="size-11 text-primary" />
      <p className="mt-1 text-xs font-bold tracking-wide text-primary">{texts.kicker}</p>
      <DialogTitle className="text-xl leading-snug">{texts.title}</DialogTitle>
      <DialogDescription className="max-w-sm">{texts.body}</DialogDescription>
      <div className="mt-2 flex w-full items-center gap-3 rounded-2xl bg-secondary px-4 py-3 text-left">
        <Sparkles aria-hidden className="size-5 shrink-0 text-primary" />
        <div className="min-w-0">
          <p className="text-sm font-semibold">{texts.cardTitle}</p>
          <p className="text-xs text-muted-foreground">{strings.cardSubtitle(label, state.chapterCount)}</p>
        </div>
      </div>
      {cta ? (
        <>
          <Button
            size="lg"
            className="mt-2 w-full"
            onClick={() => {
              events.handleCtaClick(label)
            }}
          >
            <CtaIcon cta={cta} />
            {/* Why: by the timing alone, as the other UIs word the button, even when the planned day is unknown. */}
            {ctaTitle(cta, state.timing === 'on_time', strings)}
          </Button>
          {hint && (
            <p className="flex items-center gap-1 text-xs text-muted-foreground">
              <Zap aria-hidden className="size-3.5" />
              {hint}
            </p>
          )}
        </>
      ) : (
        // Why: the button waits for the study's plan, so the free analyses it shows are right.
        <p role="status" className="mt-2 py-3 text-sm text-muted-foreground">
          {loading}
        </p>
      )}
      <Button variant="link" className="text-muted-foreground" onClick={onNeverShow}>
        {strings.neverShow}
      </Button>
    </div>
  )
}

/*
 * Why: shown when the last chapter of a plan day is read, a dialog route. It stays open until its ViewModel pops it
 * (closed, turned off for good, or replaced by the study), so closing only sends events, and the first of the two that
 * pop it is the only one sent, since a second would pop the reader below.
 */
export function DayReadingCompleteContent({ state, bookNames, events, children }: Props) {
  const { dayReadingComplete: strings, loading } = useMessages()
  const isTop = useIsTopScreen()
  const once = useOnce()
  const dismiss = () => {
    once(() => {
      events.handleDismiss()
    })
  }
  const neverShow = () => {
    once(() => {
      events.handleNeverShowAgain()
    })
  }
  return (
    <Dialog
      open={isTop}
      onOpenChange={(open) => {
        if (!open) dismiss()
      }}
    >
      <DialogContent
        // Why: the loaded sheet's body describes it; there is nothing to describe while it loads.
        {...(state ? {} : { 'aria-describedby': undefined })}
        className="inset-0 m-auto h-fit max-h-[85svh] translate-none overflow-y-auto pt-12"
      >
        <Button
          variant="ghost"
          size="icon"
          aria-label={strings.close}
          className="absolute top-2 left-2"
          onClick={dismiss}
        >
          <X aria-hidden />
        </Button>
        {state ? (
          <Loaded state={state} label={readingLabel(state.passages, bookNames)} events={events} onNeverShow={neverShow} />
        ) : (
          <>
            <DialogTitle className="sr-only">{loading}</DialogTitle>
            <p role="status" className="py-12 text-center text-sm text-muted-foreground">
              {loading}
            </p>
          </>
        )}
        {children}
      </DialogContent>
    </Dialog>
  )
}
