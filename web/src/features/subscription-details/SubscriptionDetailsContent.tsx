import { Award, CalendarDays, CircleCheck, Store, type LucideIcon } from 'lucide-react'

import { LoadingState } from '@/components/LoadingState'
import { Button } from '@/components/ui/button'
import { Dialog, DialogContent, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { useLocale, useMessages } from '@/i18n/I18nProvider'
import type { SubscriptionDetailsMessages } from '@/i18n/messages'
import { formatLocalDateTime } from '@/lib/format'
import { useOnce } from '@/lib/useOnce'
import { cn } from '@/lib/utils'
import { useIsTopScreen } from '@/navigation/screenVisibility'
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

function keyedText<K extends string>(record: Record<K, string>, key: string | null | undefined): string | null {
  return key != null && Object.hasOwn(record, key) ? record[key as K] : null
}

function LoadedDetails({ state, strings }: { state: SubscriptionDetailsState; strings: SubscriptionDetailsMessages }) {
  const locale = useLocale()
  const purchaseDate = formatLocalDateTime(state.purchaseDate, locale, dateTimeFormat)
  const expirationDate = formatLocalDateTime(state.expirationDate, locale, dateTimeFormat)
  const store = keyedText(strings.stores, state.store)
  return (
    <div className="flex flex-col gap-2">
      <dl>
        <DetailItem
          icon={CircleCheck}
          iconClassName="text-primary"
          label={strings.active}
          value={keyedText(strings.plans, state.planType) ?? strings.plans.unknown}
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
 * The Pro subscription's details: its plan, when it was bought and renews or expires, and where. The ViewModel only
 * reads the subscription, so Close, Escape and a click outside pop the route through the presenter.
 */
export function SubscriptionDetailsContent({
  state,
  events,
}: {
  state: SubscriptionDetailsState | null
  events: SubscriptionDetailsEvents
}) {
  const { subscriptionDetails: strings } = useMessages()
  // Why: closing pops the back stack once it lands, so a second close would pop the screen below too.
  const once = useOnce()
  const close = () => {
    once(() => {
      events.handleClose()
    })
  }
  const isTop = useIsTopScreen()
  return (
    <Dialog
      open={isTop}
      onOpenChange={(open) => {
        if (!open) close()
      }}
    >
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
    </Dialog>
  )
}
