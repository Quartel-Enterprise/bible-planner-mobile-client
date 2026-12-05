import { CircleCheck } from 'lucide-react'

import { PromptDialog } from '@/components/PromptDialog'
import { Button } from '@/components/ui/button'
import { useMessages } from '@/i18n/I18nProvider'
import { useOnce } from '@/lib/useOnce'

/** The events the sheet sends: CongratsPresenter's handle methods, or a test's fake. */
export interface CongratsEvents {
  handleStartExploring(): void
  handleDismiss(): void
}

/** The sheet that celebrates a purchase or a restore; both its button and a dismissal close it. */
export function CongratsContent({ events }: { events: CongratsEvents }) {
  const { congrats: strings } = useMessages()
  // Why: each event pops the back stack once it lands, so a second one would pop the screen below too.
  const once = useOnce()
  return (
    <PromptDialog
      icon={<CircleCheck aria-hidden className="size-14 text-primary" strokeWidth={1.6} />}
      title={strings.title}
      description={strings.message}
      onDismiss={() => {
        once(() => {
          events.handleDismiss()
        })
      }}
    >
      <Button
        className="w-full"
        onClick={() => {
          once(() => {
            events.handleStartExploring()
          })
        }}
      >
        {strings.button}
      </Button>
    </PromptDialog>
  )
}
