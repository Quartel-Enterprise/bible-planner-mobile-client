import { ArrowRight, Award, Check, CircleAlert, Loader2, Lock, RefreshCw } from 'lucide-react'
import { useEffect, useId, useRef, useState, type ReactNode } from 'react'

import { FrameHeader } from '@/components/FrameHeader'
import { LegalLink } from '@/components/LegalLink'
import { LoadingState } from '@/components/LoadingState'
import { ScreenBreadcrumb } from '@/components/ScreenBreadcrumb'
import { SkeletonBlock } from '@/components/SkeletonBlock'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { RadioGroup, RadioGroupItem } from '@/components/ui/radio-group'
import { useMessages } from '@/i18n/I18nProvider'
import { useOnce } from '@/lib/useOnce'
import { cn } from '@/lib/utils'
import { useScreenLabel } from '@/navigation/screenPath'
import { featureText, planStrings, selectedPlanText } from './format'
import type { PaywallEvents, PaywallLinks, PaywallPlan, PaywallState } from './model'

/*
 * Why: the selected plan is told by the primary border and a faint tint of it, never by a fill, and what the annual
 * plan saves is a neutral pill: the subscribe button is the paywall's only filled control.
 */
function PlanCard({ plan }: { plan: PaywallPlan }) {
  const { paywall: strings } = useMessages()
  const text = planStrings(plan.type, strings)
  const descriptionId = useId()
  return (
    <label
      className={cn(
        'flex cursor-pointer items-center gap-3 rounded-xl border p-3.5 has-disabled:cursor-default has-disabled:opacity-60',
        plan.isSelected ? 'border-primary bg-primary/[0.06] ring-1 ring-primary' : 'border-border hover:bg-accent/50',
      )}
    >
      <RadioGroupItem value={plan.type} aria-describedby={descriptionId} />
      <span className="flex min-w-0 flex-1 flex-col gap-0.5">
        <span className="flex flex-wrap items-center gap-1.5 text-sm leading-5 font-semibold">
          {text.title}
          {plan.savePercentage != null && (
            <Badge variant="secondary" className="rounded-full text-[11px] font-bold">
              {strings.savePercent(plan.savePercentage)}
            </Badge>
          )}
        </span>
        <span id={descriptionId} className="text-xs leading-4 text-muted-foreground">
          {text.description}
        </span>
      </span>
      <span className="flex shrink-0 flex-col items-end">
        <span className="text-base leading-6 font-semibold whitespace-nowrap">{plan.priceDescription}</span>
        <span className="text-xs leading-4 whitespace-nowrap text-muted-foreground">{text.perPeriod}</span>
      </span>
    </label>
  )
}

function PlanList({ state, events, headingId }: { state: PaywallState; events: PaywallEvents; headingId: string }) {
  const selected = state.plans.find((plan) => plan.isSelected)
  return (
    <RadioGroup
      aria-labelledby={headingId}
      className="gap-2"
      value={selected?.type ?? ''}
      onValueChange={(type) => {
        events.handlePlanSelect(type)
      }}
      disabled={state.isPurchasing}
    >
      {state.plans.map((plan) => (
        <PlanCard key={plan.type} plan={plan} />
      ))}
    </RadioGroup>
  )
}

function FeaturesSection({ state }: { state: PaywallState }) {
  const { paywall: strings } = useMessages()
  const headingId = useId()
  return (
    <section aria-labelledby={headingId} className="flex flex-col gap-3.5">
      <h2 id={headingId} className="text-xs font-bold tracking-wide text-muted-foreground">
        {strings.whatYouUnlock}
      </h2>
      <ul className="flex flex-col gap-3">
        {state.features.map((feature) => {
          const text = featureText(feature, strings)
          if (!text) return null
          return (
            <li key={feature.key} className="flex gap-2.5">
              <Check aria-hidden className="mt-0.5 size-4 shrink-0 text-primary" />
              <span className="flex flex-col gap-0.5">
                <span className="text-sm leading-5 font-semibold">{text.title}</span>
                <span className="text-xs leading-4 text-muted-foreground">{text.description}</span>
              </span>
            </li>
          )
        })}
      </ul>
    </section>
  )
}

/** The shapes of the plans and the subscribe button while the plans load. */
function PlansSkeleton() {
  return (
    <>
      <LoadingState isVisuallyHidden />
      <div className="flex flex-col gap-2">
        <SkeletonBlock className="h-[66px] rounded-xl" />
        <SkeletonBlock className="h-[66px] rounded-xl" />
      </div>
      <SkeletonBlock className="h-10" />
      <SkeletonBlock className="mx-auto h-4 w-56 max-w-full" />
    </>
  )
}

/** The shapes of what Pro unlocks while the plans, which bring the list, load. */
function FeaturesSkeleton() {
  return (
    <div aria-hidden className="flex flex-col gap-3.5">
      <SkeletonBlock className="h-3 w-36" />
      {[0, 1, 2, 3, 4].map((index) => (
        <div key={index} className="flex flex-col gap-1.5">
          <SkeletonBlock className="h-4 w-52 max-w-full" />
          <SkeletonBlock className="h-3 w-80 max-w-full" />
        </div>
      ))}
    </div>
  )
}

/** How long after a subscribe or restore click another one is taken for a click the ViewModel drops. */
const SAME_START_MS = 1000

/*
 * Why: the subscribe button, the restore link and the terms of the purchase: that it renews at the selected plan's
 * price until cancelled, where the payment goes, and the legal texts. The checkout opens in another tab and the app
 * waits for it, so while a purchase the subscribe button started runs, a notice says where to finish it; a restore,
 * which keeps the same state busy, opens no tab and shows none.
 */
function ActionSection({
  state,
  events,
  links,
}: {
  state: PaywallState
  events: PaywallEvents
  links: PaywallLinks | null
}) {
  const { paywall: strings } = useMessages()
  const selected = selectedPlanText(state.plans, strings)
  const price = selected?.price
  const renewal = selected?.renewal
  const [isCheckoutStarted, setIsCheckoutStarted] = useState(false)
  /*
   * Why: the ViewModel takes the first of two quick clicks and drops the second, and turns the buttons off only a
   * moment later, so the click that says which of the two is running is the first one too: a click right after
   * another changes nothing here. Once the busy state ends the ViewModel takes the next click whenever it comes, so the
   * window closes then too, or a purchase that failed fast would hide what the next click started.
   */
  const lastStartAt = useRef(Number.NEGATIVE_INFINITY)
  useEffect(() => {
    if (!state.isPurchasing) lastStartAt.current = Number.NEGATIVE_INFINITY
  }, [state.isPurchasing])
  const start = (isCheckout: boolean) => {
    const now = performance.now()
    if (now - lastStartAt.current < SAME_START_MS) return
    lastStartAt.current = now
    setIsCheckoutStarted(isCheckout)
  }
  return (
    <div className="flex flex-col items-center gap-2.5">
      <Button
        size="lg"
        className="w-full"
        disabled={state.isPurchasing}
        aria-busy={state.isPurchasing}
        onClick={() => {
          start(true)
          events.handleSubscribe()
        }}
      >
        {state.isPurchasing ? (
          <Loader2 aria-hidden className="animate-spin" />
        ) : (
          <>
            <span className="min-w-0 truncate">
              {strings.subscribe}
              {price && ` · ${price}`}
            </span>
            <ArrowRight aria-hidden />
          </>
        )}
      </Button>
      {/* Why: the live region is there before its text, which screen readers need to announce the notice. */}
      <div role="status" className="w-full empty:hidden">
        {state.isPurchasing && isCheckoutStarted && (
          <p className="rounded-lg bg-muted px-3 py-2.5 text-xs leading-4">{strings.finishInBrowser}</p>
        )}
      </div>
      <p className="text-center text-sm text-muted-foreground">
        {strings.alreadySubscribed}{' '}
        <button
          type="button"
          className="rounded-sm font-semibold text-primary underline-offset-2 outline-none hover:underline focus-visible:ring-[3px] focus-visible:ring-ring/50 disabled:opacity-50"
          disabled={state.isPurchasing}
          onClick={() => {
            start(false)
            events.handleRestore()
          }}
        >
          {strings.restorePurchase}
        </button>
      </p>
      <p className="flex gap-2 text-xs leading-4 text-muted-foreground">
        <Lock aria-hidden className="mt-px size-3.5 shrink-0" />
        <span>
          {renewal && `${renewal} `}
          {strings.paymentInfo(state.storeName)}
        </span>
      </p>
      {links && (
        <p className="text-xs leading-4 text-muted-foreground">
          <LegalLink href={links.termsOfServiceUrl}>{strings.termsOfService}</LegalLink>
          {' · '}
          <LegalLink href={links.privacyPolicyUrl}>{strings.privacyPolicy}</LegalLink>
        </p>
      )}
    </div>
  )
}

/** The card that sells: the plans to choose from and the subscribe button, their shapes while they load, or why not. */
function PurchaseCard({
  state,
  events,
  links,
  onRetry,
  isRetried,
}: {
  state: PaywallState
  events: PaywallEvents | null
  links: PaywallLinks | null
  onRetry: () => void
  isRetried: boolean
}) {
  const { paywall: strings, error } = useMessages()
  const headingId = useId()
  const headingRef = useRef<HTMLHeadingElement>(null)
  /*
   * Why: a retry draws the paywall anew, which takes the retry button and the focus it had away, so the card's heading
   * takes it: the keyboard and a screen reader go on from the plans instead of from the top of the page.
   */
  useEffect(() => {
    if (isRetried) headingRef.current?.focus()
  }, [isRetried])
  return (
    <section
      aria-labelledby={headingId}
      className="flex flex-col gap-3.5 rounded-xl border bg-card p-4 md:p-5 lg:col-start-2 lg:row-span-2 lg:row-start-1 lg:self-start"
    >
      <h2 id={headingId} ref={headingRef} tabIndex={-1} className="text-base leading-6 font-semibold outline-none">
        {strings.choosePlan}
      </h2>
      {state.status === 'success' && events ? (
        <>
          <PlanList state={state} events={events} headingId={headingId} />
          <ActionSection state={state} events={events} links={links} />
        </>
      ) : state.status === 'error' ? (
        <div role="alert" className="flex flex-col items-start gap-3 rounded-xl border border-destructive p-4 text-sm">
          <p className="flex gap-2.5">
            <CircleAlert aria-hidden className="mt-0.5 size-4 shrink-0 text-destructive" />
            {strings.loadError}
          </p>
          <Button variant="outline" onClick={onRetry}>
            <RefreshCw aria-hidden />
            {error.retry}
          </Button>
        </div>
      ) : (
        <PlansSkeleton />
      )}
    </section>
  )
}

/**
 * The paywall, inside the app's frame: its title, the card with the plans and the subscribe button, and what Pro
 * unlocks. A phone and a tablet read them in that order, in one column; the desktop puts what Pro unlocks under the
 * title and the card beside them. children go after the content (its snackbar).
 */
export function PaywallContent({
  state,
  events,
  links = null,
  onRetry,
  isRetried = false,
  children,
}: {
  /** null until the presenter's first state, when the page shows the shapes of the plans. */
  state: PaywallState | null
  /** null until the presenter exists, when there is nothing to send events to. */
  events: PaywallEvents | null
  /** Where the legal texts are; null leaves their links out. */
  links?: PaywallLinks | null
  /** Loads the plans again after they failed to load. */
  onRetry: () => void
  /** True for a paywall drawn anew by a retry, which takes the focus the retry button had. */
  isRetried?: boolean
  children?: ReactNode
}) {
  const { paywall: strings } = useMessages()
  // Why: going back pops the back stack once it lands, so a second click would pop the screen below too.
  const once = useOnce()
  const title = `${strings.titleBecome} ${strings.titlePro}`
  /*
   * Why: every way out the app draws (not the browser's Back button, which pops the stack itself, as before) sends the
   * paywall's own back, which its ViewModel tracks as the dismissal of the purchase funnel: a crumb or a tab that goes
   * further back than one screen too, hence the flag. Before the presenter exists there is no ViewModel to hear it, so
   * the paywall leaves no back and the app pops the stack itself.
   */
  const leave = events
    ? () => {
        once(() => {
          events.handleBack()
        })
      }
    : undefined
  useScreenLabel(title, leave, true)
  const loading = { status: 'loading', plans: [], features: [], isPurchasing: false, storeName: '' }
  const current = (events && state) ?? loading
  return (
    <>
      <FrameHeader>
        <ScreenBreadcrumb current={title} />
      </FrameHeader>
      <main className="p-4 md:p-6 lg:px-8">
        <div className="mx-auto grid max-w-[560px] gap-5 lg:max-w-[1040px] lg:grid-cols-[minmax(0,1fr)_420px] lg:grid-rows-[auto_1fr] lg:gap-x-12 lg:gap-y-7">
          <div className="flex items-center gap-3">
            <span
              aria-hidden
              className="flex size-12 shrink-0 items-center justify-center rounded-2xl bg-muted text-primary"
            >
              <Award className="size-6" />
            </span>
            <div className="flex flex-col gap-0.5">
              <h1 className="text-3xl leading-9 font-semibold tracking-tight">{title}</h1>
              <p className="text-sm text-muted-foreground">{strings.subtitle}</p>
            </div>
          </div>
          <PurchaseCard state={current} events={events} links={links} onRetry={onRetry} isRetried={isRetried} />
          {current.status === 'success' && <FeaturesSection state={current} />}
          {current.status === 'loading' && <FeaturesSkeleton />}
        </div>
      </main>
      {children}
    </>
  )
}
