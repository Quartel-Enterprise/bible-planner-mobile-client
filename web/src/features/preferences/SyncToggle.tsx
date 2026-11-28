import { useId } from 'react'

import { Switch } from '@/components/ui/switch'
import { useMessages } from '@/i18n/I18nProvider'
import { cn } from '@/lib/utils'
import type { SyncEvents } from './model'

interface Props {
  isOn: boolean
  isLoggedIn: boolean
  description: string
  events: SyncEvents
}

/*
 * Why: saving a preference to the account needs one, so logged out the switch stays off and a click asks the
 * ViewModel to explain why (its login warning) instead of turning it on, as the shared row does.
 */
export function SyncToggle({ isOn, isLoggedIn, description, events }: Props) {
  const { preferences: strings } = useMessages()
  const switchId = useId()
  const descriptionId = useId()
  return (
    <div className={cn('flex flex-col gap-1', !isLoggedIn && 'opacity-60')}>
      <div className="flex items-center justify-between gap-4">
        <label htmlFor={switchId} className="text-sm font-medium">
          {strings.syncTitle}
        </label>
        <Switch
          id={switchId}
          aria-describedby={descriptionId}
          checked={isOn && isLoggedIn}
          onCheckedChange={(checked) => {
            if (isLoggedIn) {
              events.handleSyncToggle(checked)
            } else {
              events.handleSyncBlockedClick()
            }
          }}
        />
      </div>
      <p id={descriptionId} className="text-sm text-muted-foreground">
        {description}
      </p>
    </div>
  )
}
