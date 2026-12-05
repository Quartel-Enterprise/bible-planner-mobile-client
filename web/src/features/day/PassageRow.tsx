import { Button } from '@/components/ui/button'
import { Checkbox } from '@/components/ui/checkbox'
import { useMessages } from '@/i18n/I18nProvider'
import { cn } from '@/lib/utils'
import { rowTitle, versesText } from './format'
import type { BookNames, DayEvents, DayPassageRow } from './model'

interface Props {
  row: DayPassageRow
  rowIndex: number
  bookNames: BookNames
  events: DayEvents
}

/** One chapter of the day, or a whole book: its read checkbox, its name and the button that opens it in the reader. */
export function PassageRow({ row, rowIndex, bookNames, events }: Props) {
  const { day: strings } = useMessages()
  const title = rowTitle(row, bookNames)
  const verses = versesText(row, strings)
  return (
    <li className="flex min-h-[52px] items-center gap-3 px-4 py-2">
      <Checkbox
        className="size-[18px]"
        checked={row.isRead}
        aria-label={row.isRead ? strings.markPassageUnread(title) : strings.markPassageRead(title)}
        onCheckedChange={() => {
          events.handlePassageReadToggle(rowIndex)
        }}
      />
      <span className="flex min-w-0 flex-1 flex-col">
        <span className={cn('text-sm font-medium', row.isRead && 'text-muted-foreground')}>{title}</span>
        {verses && <span className="text-[13px] leading-[18px] text-muted-foreground">{verses}</span>}
        <span className="sr-only">, {row.isRead ? strings.statusRead : strings.statusUnread}</span>
      </span>
      <Button
        variant="outline"
        size="sm"
        aria-label={strings.readPassageLabel(title)}
        onClick={() => {
          events.handlePassageClick(rowIndex)
        }}
      >
        {strings.readPassage}
      </Button>
    </li>
  )
}
