import { Award, CalendarDays, CircleCheck, Store, type LucideIcon } from 'lucide-react'

import { LoadingState } from '@/components/LoadingState'
import { RouteDialog } from '@/components/RouteDialog'
import { Button } from '@/components/ui/button'
import { DialogContent, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { useLocale, useMessages } from '@/i18n/I18nProvider'
import type { SubscriptionDetailsMessages } from '@/i18n/messages'
import { formatLocalDateTime } from '@/lib/format'
import { keyedLookup } from '@/lib/keyed'
import { useOnce } from '@/lib/useOnce'
import { cn } from '@/lib/utils'
import type { SubscriptionDetailsEvents, SubscriptionDetailsState } from './model'

const dateTimeFormat: Intl.DateTimeFormatOptions = { dateStyle: 'medium', timeStyle: 'short' }

function DetailItem({
  icon: Icon,
  label,
  value,
  iconClassName,
}: {
  icon: LucideIcon
  label: string
  value: string
  iconClassName?: string
}) {
  return (
    <div className="flex items-center gap-4 py-2">
      <Icon aria-hidden className={cn('size-5 shrink-0 text-muted-foreground', iconClassName)} />
      <div className="flex min-w-0 flex-col">
        <dt className="font-medium">{label}</dt>
        <dd className="text-sm text-muted-foreground">{value}</dd>
      </div>
    </div>
  )
}

function LoadedDetails({ state, strings }: { state: SubscriptionDetailsState; strings: SubscriptionDetailsMessages }) {
  const locale = useLocale()
  const purchaseDate = formatLocalDateTime(state.purchaseDate, locale, dateTimeFormat)
  const expirationDate = formatLocalDateTime(state.expirationDate, locale, dateTimeFormat)
  const store = keyedLookup(strings.stores, state.store, null)
  return (
    <div className="flex flex-col gap-2">
      <dl>
        <DetailItem
          icon={CircleCheck}
          iconClassName="text-primary"
          label={strings.active}
          value={keyedLookup(strings.plans, state.planType, strings.plans.unknown)}
        />
      </dl>
      <h3 className="border-t pt-4 text-sm font-semibold text-primary">{strings.purchaseTitle}</h3>
      <dl>
        {purchaseDate && <DetailItem icon={CalendarDays} label={strings.purchaseDate} value={purchaseDate} />}
        {expirationDate && (
          <DetailItem
            icon={CalendarDays}
            label={state.willRenew ? strings.renews : strings.expires}
            value={expirationDate}
          />
        )}
        {store && <DetailItem icon={Store} label={strings.origin} value={store} />}
      </dl>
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
        <DialogHeader className="items-center gap-3 text-center">
          <Award aria-hidden className="size-6 text-primary" />
          <DialogTitle>{strings.title}</DialogTitle>
        </DialogHeader>
        <DetailsBody state={state} />
        <DialogFooter>
          <Button variant="ghost" className="text-primary hover:text-primary" onClick={close}>
            {strings.close}
          </Button>
        </DialogFooter>
      </DialogContent>
    </RouteDialog>
  )
}
