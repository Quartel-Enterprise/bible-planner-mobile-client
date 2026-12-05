import { Award, ExternalLink } from 'lucide-react'
import type { ReactNode } from 'react'

import { CheckDot } from '@/components/CheckDot'
import { LoadingState } from '@/components/LoadingState'
import { RouteDialog } from '@/components/RouteDialog'
import { Button } from '@/components/ui/button'
import { DialogContent, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { useLocale, useMessages } from '@/i18n/I18nProvider'
import type { SubscriptionDetailsMessages } from '@/i18n/messages'
import { formatLocalDateTime } from '@/lib/format'
import { keyedLookup } from '@/lib/keyed'
import { useOnce } from '@/lib/useOnce'
import type { SubscriptionDetailsEvents, SubscriptionDetailsState } from './model'

const dateTimeFormat: Intl.DateTimeFormatOptions = { dateStyle: 'medium', timeStyle: 'short' }

/** A row of a card: a label over its value, after what the row starts with. */
function DetailRow({ lead, label, value }: { lead?: ReactNode; label: string; value: string }) {
  return (
    <div className="flex min-h-[52px] items-center gap-3 px-4 py-2">
      {lead}
      <div className="flex min-w-0 flex-col">
        <dt className="text-sm leading-5 font-medium">{label}</dt>
        <dd className="text-[13px] leading-[18px] text-muted-foreground">{value}</dd>
      </div>
    </div>
  )
}

/*
 * Why: a subscription can only be changed or cancelled where it was bought. Google Play's own page opens in any
 * browser, so a subscription from there gets the row; the App Store's only opens on an Apple device, so one from there
 * names the store instead. One bought on the website has no page to open yet, so it gets neither.
 */
function ManageSection({
  state,
  strings,
  events,
}: {
  state: SubscriptionDetailsState
  strings: SubscriptionDetailsMessages
  events: SubscriptionDetailsEvents
}) {
  const { opensInNewTab } = useMessages()
  if (state.store === 'play_store') {
    return (
      <button
        type="button"
        className="flex min-h-[52px] w-full items-center gap-3 rounded-xl border px-4 py-2 text-left text-sm leading-5 font-medium transition-colors outline-none hover:bg-accent/50 focus-visible:ring-[3px] focus-visible:ring-ring/50"
        onClick={() => {
          events.handleManageSubscription()
        }}
      >
        <span className="flex-1">
          {strings.manage}
          <span className="sr-only"> {opensInNewTab}</span>
        </span>
        <ExternalLink aria-hidden className="size-4 text-muted-foreground" />
      </button>
    )
  }
  if (state.store === 'app_store') {
    return <p className="px-1 text-xs leading-4 text-muted-foreground">{strings.manageAppStore}</p>
  }
  return null
}

function LoadedDetails({
  state,
  strings,
  events,
}: {
  state: SubscriptionDetailsState
  strings: SubscriptionDetailsMessages
  events: SubscriptionDetailsEvents
}) {
  const locale = useLocale()
  const purchaseDate = formatLocalDateTime(state.purchaseDate, locale, dateTimeFormat)
  const expirationDate = formatLocalDateTime(state.expirationDate, locale, dateTimeFormat)
  const store = keyedLookup(strings.stores, state.store, null)
  return (
    <div className="flex flex-col gap-4">
      <dl className="rounded-xl border">
        <DetailRow
          lead={<CheckDot />}
          label={strings.active}
          value={keyedLookup(strings.plans, state.planType, strings.plans.unknown)}
        />
      </dl>
      <div className="rounded-xl border">
        <h3 className="px-4 pt-4 pb-2.5 text-base leading-6 font-semibold">
          {strings.purchaseTitle}
        </h3>
        <dl className="divide-y border-t">
          {purchaseDate && <DetailRow label={strings.purchaseDate} value={purchaseDate} />}
          {expirationDate && (
            <DetailRow label={state.willRenew ? strings.renews : strings.expires} value={expirationDate} />
          )}
          {store && <DetailRow label={strings.origin} value={store} />}
        </dl>
      </div>
      <ManageSection state={state} strings={strings} events={events} />
    </div>
  )
}

function DetailsBody({
  state,
  events,
}: {
  state: SubscriptionDetailsState | null
  events: SubscriptionDetailsEvents
}) {
  const { subscriptionDetails: strings, error } = useMessages()
  if (state?.status === 'loaded') return <LoadedDetails state={state} strings={strings} events={events} />
  if (state?.status === 'error') return <p className="text-sm text-muted-foreground">{error.message}</p>
  return <LoadingState />
}

/**
 * The Pro subscription's details: its plan, when it was bought and renews or expires, where, and how to manage it
 * (the ViewModel tracks the click and opens the store's page; the dialog stays open). Close, Escape and a
 * click outside send the ViewModel its dismissal, which it tracks before popping the route; without a subscription to
 * describe they send OnNothingToShow instead, which it doesn't track.
 */
export function SubscriptionDetailsContent({
  state,
  events,
}: {
  state: SubscriptionDetailsState | null
  events: SubscriptionDetailsEvents
}) {
  const { subscriptionDetails: strings } = useMessages()
  // Why: the ViewModel already leaves once; this keeps Close and the dialog's dismiss from sending two events anyway.
  const once = useOnce()
  const close = () => {
    once(() => {
      if (state?.status === 'error') {
        events.handleNothingToShow()
      } else {
        events.handleClose()
      }
    })
  }
  return (
    <RouteDialog onDismiss={close}>
      <DialogContent aria-describedby={undefined} className="max-h-[85svh] overflow-y-auto sm:max-w-md">
        <DialogHeader className="flex-row items-center gap-3 text-left">
          <Award aria-hidden className="size-[22px] shrink-0 text-primary" />
          <DialogTitle>{strings.title}</DialogTitle>
        </DialogHeader>
        <DetailsBody state={state} events={events} />
        <DialogFooter>
          <Button variant="outline" onClick={close}>
            {strings.close}
          </Button>
        </DialogFooter>
      </DialogContent>
    </RouteDialog>
  )
}
