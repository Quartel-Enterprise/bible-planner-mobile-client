import { ChevronRight } from 'lucide-react'
import { useId } from 'react'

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

/** One chapter of the day, or a whole book: its read checkbox and a button that opens it in the reader. */
export function PassageRow({ row, rowIndex, bookNames, events }: Props) {
  const { day: strings } = useMessages()
  const hintId = useId()
  const title = rowTitle(row, bookNames)
  const verses = versesText(row, strings)
  return (
    <li className="flex items-center gap-3 px-4 py-2">
      <Checkbox
        className="size-5"
        checked={row.isRead}
        aria-label={row.isRead ? strings.markPassageUnread(title) : strings.markPassageRead(title)}
        onCheckedChange={() => {
          events.handlePassageReadToggle(rowIndex)
        }}
      />
      <button
        type="button"
        aria-describedby={hintId}
        className="-my-1 flex min-w-0 flex-1 items-center gap-2 rounded-md py-1 text-left outline-none focus-visible:ring-[3px] focus-visible:ring-ring/50"
        onClick={() => {
          events.handlePassageClick(rowIndex)
        }}
      >
        <span className="flex min-w-0 flex-1 flex-col">
          <span className={cn('font-medium', row.isRead && 'text-muted-foreground')}>{title}</span>
          {verses && <span className="text-sm text-muted-foreground">{verses}</span>}
          <span className="sr-only">, {row.isRead ? strings.statusRead : strings.statusUnread}</span>
        </span>
        <ChevronRight aria-hidden className="size-4 shrink-0 text-muted-foreground" />
      </button>
      <span id={hintId} hidden>
        {strings.openChapterHint}
      </span>
    </li>
  )
}
