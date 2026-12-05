import { EllipsisVertical } from 'lucide-react'

import { Button } from '@/components/ui/button'
import {
  DropdownMenu,
  DropdownMenuCheckboxItem,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu'
import { useMessages } from '@/i18n/I18nProvider'
import { useScreenOverlay } from '@/navigation/screenVisibility'
import type { ReadEvents, ReaderSettings } from './model'

/*
 * Why: the reader's shortcuts, at the end of its header as the apps draw them at the end of their top bar. The
 * ViewModel navigates or flips the setting and tracks both, so an option only names itself by ReaderMoreOption's key.
 * The reading ruler isn't listed: the web reader doesn't draw it, as its appearance settings don't offer it.
 * Non-modal, since an option opens the Bible versions dialog while the menu still closes (see useReportedMenu).
 */
export function ReadMoreOptionsMenu({ settings, events }: { settings: ReaderSettings; events: ReadEvents }) {
  const { read: strings } = useMessages()
  const menu = useScreenOverlay((isOpen) => {
    if (isOpen) events.handleMoreOptionsClick()
  })
  return (
    <DropdownMenu {...menu} modal={false}>
      <DropdownMenuTrigger asChild>
        <Button variant="ghost" size="icon" aria-label={strings.moreOptions} className="-me-2 ms-auto shrink-0">
          <EllipsisVertical aria-hidden />
        </Button>
      </DropdownMenuTrigger>
      <DropdownMenuContent align="end">
        <DropdownMenuItem
          inset
          onSelect={() => {
            events.handleMoreOptionSelect('annotations')
          }}
        >
          {strings.annotations}
        </DropdownMenuItem>
        <DropdownMenuItem
          inset
          onSelect={() => {
            events.handleMoreOptionSelect('bible_versions')
          }}
        >
          {strings.manageBibleVersions}
        </DropdownMenuItem>
        <DropdownMenuCheckboxItem
          checked={settings.isVerticalReadingEnabled}
          onSelect={() => {
            events.handleMoreOptionSelect('vertical_reading')
          }}
        >
          {strings.verticalReading}
        </DropdownMenuCheckboxItem>
      </DropdownMenuContent>
    </DropdownMenu>
  )
}
