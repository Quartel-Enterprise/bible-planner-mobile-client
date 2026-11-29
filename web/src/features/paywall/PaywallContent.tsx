import { ArrowRight, Award, Check, Loader2, Lock } from 'lucide-react'
import { useId, type ReactNode } from 'react'

import { LoadingState } from '@/components/LoadingState'
import { ScreenHeader } from '@/components/ScreenHeader'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { RadioGroup, RadioGroupItem } from '@/components/ui/radio-group'
import { useMessages } from '@/i18n/I18nProvider'
import { useOnce } from '@/lib/useOnce'
import { cn } from '@/lib/utils'
import { featureText, planStrings, selectedPlanPrice } from './format'
import type { PaywallEvents, PaywallPlan, PaywallState } from './model'

function PlanCard({ plan }: { plan: PaywallPlan }) {
  const { paywall: strings } = useMessages()
  const text = planStrings(plan.type, strings)
  const descriptionId = useId()
  return (
    <label
      className={cn(
        'relative flex cursor-pointer items-center gap-3.5 rounded-2xl border-[1.5px] px-4 py-3.5',
        plan.isSelected ? 'border-primary bg-primary/10' : 'border-border hover:bg-accent/50',
      )}
    >
      <RadioGroupItem value={plan.type} aria-describedby={descriptionId} />
      <span className="flex min-w-0 flex-1 flex-col gap-0.5">
        <span className="flex flex-wrap items-center gap-2 font-semibold">
          {text.title}
          {plan.savePercentage != null && <Badge>{strings.savePercent(plan.savePercentage)}</Badge>}
        </span>
        <span id={descriptionId} className="text-sm text-muted-foreground">
          {text.description}
        </span>
      </span>
      <span className="flex shrink-0 flex-col items-end">
        <span className="font-bold whitespace-nowrap">{plan.priceDescription}</span>
        <span className="text-xs whitespace-nowrap text-muted-foreground">{text.perPeriod}</span>
      </span>
    </label>
  )
}

function PlansSection({ state, events }: { state: PaywallState; events: PaywallEvents }) {
  const { paywall: strings } = useMessages()
  const headingId = useId()
  const selected = state.plans.find((plan) => plan.isSelected)
  return (
    <section className="flex flex-col gap-3">
      <h2 id={headingId} className="text-sm font-semibold text-muted-foreground">
        {strings.choosePlan}
      </h2>
      <RadioGroup
        aria-labelledby={headingId}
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
    </section>
  )
}

function FeaturesSection({ state }: { state: PaywallState }) {
  const { paywall: strings } = useMessages()
  const headingId = useId()
  return (
    <section aria-labelledby={headingId} className="flex flex-col gap-4">
      <h2 id={headingId} className="text-xs font-semibold tracking-wide text-muted-foreground">
        {strings.whatYouUnlock}
      </h2>
      <ul className="flex flex-col gap-4">
        {state.features.map((feature) => {
          const text = featureText(feature, strings)
          if (!text) return null
          return (
            <li key={feature.key} className="flex gap-3">
              <span
                aria-hidden
                className="flex size-7 shrink-0 items-center justify-center rounded-full bg-primary/15 text-primary"
              >
                <Check className="size-4" />
              </span>
              <span className="flex flex-col gap-0.5">
                <span className="font-medium">{text.title}</span>
                <span className="text-sm text-muted-foreground">{text.description}</span>
              </span>
            </li>
          )
        })}
      </ul>
    </section>
  )
}

/** The subscribe button, the restore link and where the payment goes, or the error when the plans didn't load. */
function ActionSection({ state, events }: { state: PaywallState; events: PaywallEvents }) {
  const { paywall: strings } = useMessages()
  if (state.status === 'error') {
    return (
      <p role="alert" className="rounded-xl border border-destructive p-4 text-sm text-destructive">
        {strings.loadError}
      </p>
    )
  }
  if (state.status !== 'success') return <LoadingState />
  const price = selectedPlanPrice(state.plans, strings)
  return (
    <div className="flex flex-col items-center gap-3">
      <Button
        className="h-12 w-full rounded-xl text-base"
        disabled={state.isPurchasing}
        aria-busy={state.isPurchasing}
        onClick={() => {
          events.handleSubscribe()
        }}
      >
        {state.isPurchasing ? (
          <Loader2 aria-hidden className="size-5 animate-spin" />
        ) : (
          <>
            <span className="font-semibold">{strings.subscribe}</span>
            {/* Why: the space keeps the price a word of its own in the button's accessible name. */}
            {price && ' '}
            {price && <span className="truncate font-medium opacity-75">· {price}</span>}
            <ArrowRight aria-hidden />
          </>
        )}
      </Button>
      <p className="text-center text-xs text-muted-foreground">
        {strings.alreadySubscribed}{' '}
        <button
          type="button"
          className="rounded-sm font-semibold text-primary underline-offset-2 outline-none hover:underline focus-visible:ring-[3px] focus-visible:ring-ring/50 disabled:opacity-50"
          disabled={state.isPurchasing}
          onClick={() => {
            events.handleRestore()
          }}
        >
          {strings.restorePurchase}
        </button>
      </p>
      <p className="flex items-center gap-1.5 text-center text-xs text-muted-foreground">
        <Lock aria-hidden className="size-3.5 shrink-0" />
        {strings.paymentInfo(state.storeName)}
      </p>
    </div>
  )
}

/**
 * The paywall: the plans to choose from, what Pro unlocks and the subscribe button. On a phone the plans come first
 * and the button stays at the window's bottom; on a wide window what Pro unlocks sits beside the plans and the button,
 * as the other UIs' landscape layout does. children go after the content (its snackbar).
 */
export function PaywallContent({
  state,
  events,
  children,
}: {
  state: PaywallState | null
  events: PaywallEvents
  children?: ReactNode
}) {
  const { paywall: strings } = useMessages()
  // Why: going back pops the back stack once it lands, so a second click would pop the screen below too.
  const once = useOnce()
  const current = state ?? { status: 'loading', plans: [], features: [], isPurchasing: false, storeName: '' }
  return (
    <>
      <ScreenHeader
        title={`${strings.titleBecome} ${strings.titlePro}`}
        backLabel={strings.back}
        onBack={() => {
          once(() => {
            events.handleBack()
          })
        }}
      />
      <main className="mx-auto grid max-w-5xl gap-8 px-4 pt-6 lg:grid-cols-2 lg:grid-rows-[auto_1fr] lg:gap-x-12 lg:pb-10">
        <div className="flex flex-col gap-8 lg:col-start-2 lg:row-start-1">
          <p className="flex items-center gap-3 text-muted-foreground">
            <span
              aria-hidden
              className="flex size-10 shrink-0 items-center justify-center rounded-xl bg-primary/15 text-primary"
            >
              <Award className="size-5" />
            </span>
            {strings.subtitle}
          </p>
          {current.status === 'success' && <PlansSection state={current} events={events} />}
        </div>
        {current.status === 'success' && (
          <div className="lg:col-start-1 lg:row-span-2 lg:row-start-1 lg:rounded-2xl lg:bg-muted/50 lg:p-8">
            <FeaturesSection state={current} />
          </div>
        )}
        <div className="sticky bottom-0 -mx-4 border-t bg-background px-4 pt-3.5 pb-5 lg:static lg:col-start-2 lg:row-start-2 lg:mx-0 lg:self-start lg:border-0 lg:p-0">
          <ActionSection state={current} events={events} />
        </div>
      </main>
      {children}
    </>
  )
}
