import { Award } from 'lucide-react'

import { PromptDialog } from '@/components/PromptDialog'
import { Button } from '@/components/ui/button'
import { useMessages } from '@/i18n/I18nProvider'
import { useOnce } from '@/lib/useOnce'
import { paywallTeaserCopy } from './format'

/** The events the sheet sends: PaywallTeaserPresenter's handle methods, or a test's fake. */
export interface PaywallTeaserEvents {
  handleSubscribe(): void
  handleDismiss(): void
}

/*
 * Why: the sheet that tells what Pro adds where a free limit stops the user, a dialog route. Subscribe replaces it with
 * the paywall; its dismiss button, Escape and a click outside pop it.
 */
export function PaywallTeaserContent({ reason, events }: { reason: string; events: PaywallTeaserEvents }) {
  const { paywallTeaser: strings } = useMessages()
  const copy = paywallTeaserCopy(reason, strings)
  // Why: each event pops the back stack once it lands, so a second one would pop the screen below too.
  const once = useOnce()
  const dismiss = () => {
    once(() => {
      events.handleDismiss()
    })
  }
  return (
    <PromptDialog
      icon={
        <span aria-hidden className="flex size-12 items-center justify-center rounded-2xl bg-muted text-primary">
          <Award className="size-[22px]" />
        </span>
      }
      title={copy.title}
      description={copy.body}
      onDismiss={dismiss}
    >
      <Button
        className="w-full"
        onClick={() => {
          once(() => {
            events.handleSubscribe()
          })
        }}
      >
        {strings.subscribe}
      </Button>
      <Button variant="ghost" className="w-full" onClick={dismiss}>
        {copy.dismiss}
      </Button>
    </PromptDialog>
  )
}
