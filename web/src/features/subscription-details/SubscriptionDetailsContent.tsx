import { Award } from 'lucide-react'
import { useId, type ReactNode } from 'react'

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

function LoadedDetails({ state, strings }: { state: SubscriptionDetailsState; strings: SubscriptionDetailsMessages }) {
  const locale = useLocale()
  const headingId = useId()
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
      <section aria-labelledby={headingId} className="rounded-xl border">
        <h3 id={headingId} className="px-4 pt-4 pb-2.5 text-base leading-6 font-semibold">
          {strings.purchaseTitle}
        </h3>
        <dl className="divide-y border-t">
          {purchaseDate && <DetailRow label={strings.purchaseDate} value={purchaseDate} />}
          {expirationDate && (
            <DetailRow label={state.willRenew ? strings.renews : strings.expires} value={expirationDate} />
          )}
          {store && <DetailRow label={strings.origin} value={store} />}
        </dl>
      </section>
    </div>
  )
}

function DetailsBody({ state }: { state: SubscriptionDetailsState | null }) {
  const { subscriptionDetails: strings, error } = useMessages()
  if (state?.status === 'loaded') return <LoadedDetails state={state} strings={strings} />
  if (state?.status === 'error') return <p className="text-sm text-muted-foreground">{error.message}</p>
  return <LoadingState />
}

/**
 * The Pro subscription's details: its plan, when it was bought and renews or expires, and where. Close, Escape and a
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
        <DetailsBody state={state} />
        <DialogFooter>
          <Button variant="outline" onClick={close}>
            {strings.close}
          </Button>
        </DialogFooter>
      </DialogContent>
    </RouteDialog>
  )
}
