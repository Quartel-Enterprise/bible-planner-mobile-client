import { BookOpen, Bookmark, CalendarDays, Check, ChevronDown, Highlighter, LayoutGrid, NotebookPen, type LucideIcon } from 'lucide-react'
import type { ReactNode } from 'react'

import { Button } from '@/components/ui/button'
import {
  DropdownMenu,
  DropdownMenuCheckboxItem,
  DropdownMenuContent,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu'
import { useLocale, useMessages } from '@/i18n/I18nProvider'
import type { AnnotationTypeKey } from '@/i18n/messages'
import { bookName } from '@/lib/format'
import { cn } from '@/lib/utils'
import { colorName, labelOf, periodLabel, swatchColor } from './format'
import type { AnnotationColorFilter, AnnotationsContent, AnnotationsEvents, BookNames } from './model'
import { useReportedMenu } from './useReportedMenu'

const typeIcons: Record<AnnotationTypeKey, LucideIcon> = {
  all: LayoutGrid,
  highlights: Highlighter,
  saved: Bookmark,
  notes: NotebookPen,
}

interface Props {
  content: AnnotationsContent
  bookNames: BookNames
  events: AnnotationsEvents
}

/** The types: picking the selected one again goes back to every type, as the ViewModel decides. */
function TypeFilters({ content, events }: Omit<Props, 'bookNames'>) {
  const strings = useMessages().annotations
  return (
    <div className="flex flex-wrap gap-2">
      {content.typeFilters.map((filter) => {
        const Icon = typeIcons[filter.type as AnnotationTypeKey] as LucideIcon | undefined
        return (
          <Button
            key={filter.type}
            size="sm"
            variant={filter.isSelected ? 'secondary' : 'outline'}
            aria-pressed={filter.isSelected}
            className={cn('rounded-full', !filter.isSelected && 'bg-background')}
            onClick={() => {
              events.handleTypeFilterClick(filter.type)
            }}
          >
            {Icon && <Icon aria-hidden />}
            {labelOf(strings.types, filter.type)}
          </Button>
        )
      })}
    </div>
  )
}

/** A filter that opens a menu of options, with a check on the selected one. */
function MenuFilter({
  icon: Icon,
  label,
  isActive,
  onOpen,
  events,
  children,
}: {
  icon: LucideIcon
  label: string
  isActive: boolean
  onOpen: () => void
  events: AnnotationsEvents
  children: (pick: (action: () => void) => void) => ReactNode
}) {
  const { pick, ...menu } = useReportedMenu(onOpen, () => {
    events.handleFilterMenuDismiss()
  })
  return (
    <DropdownMenu {...menu}>
      <DropdownMenuTrigger asChild>
        <Button
          size="sm"
          variant={isActive ? 'secondary' : 'outline'}
          className={cn('max-w-56 rounded-full', !isActive && 'bg-background')}
        >
          <Icon aria-hidden />
          <span className="truncate">{label}</span>
          <ChevronDown aria-hidden />
        </Button>
      </DropdownMenuTrigger>
      <DropdownMenuContent align="start" className="max-h-80 overflow-y-auto">
        {children(pick)}
      </DropdownMenuContent>
    </DropdownMenu>
  )
}

function BookFilter({ content, bookNames, events }: Props) {
  const strings = useMessages().annotations
  const selected = content.selectedBookId
  return (
    <MenuFilter
      icon={BookOpen}
      label={selected ? bookName(selected, bookNames) : strings.filterBook}
      isActive={selected != null}
      onOpen={() => {
        events.handleBookMenuOpen()
      }}
      events={events}
    >
      {(pick) =>
        content.bookFilters.map((filter) => (
          <DropdownMenuCheckboxItem
            key={filter.bookId ?? 'all'}
            checked={filter.isSelected}
            onSelect={() => {
              pick(() => {
                events.handleBookSelect(filter.bookId ?? null)
              })
            }}
          >
            {`${filter.bookId ? bookName(filter.bookId, bookNames) : strings.allBooks} (${String(filter.count)})`}
          </DropdownMenuCheckboxItem>
        ))
      }
    </MenuFilter>
  )
}

/** The periods; the custom one opens the range picker until a range is applied. */
function PeriodFilter({ content, events }: Omit<Props, 'bookNames'>) {
  const strings = useMessages().annotations
  const locale = useLocale()
  return (
    <MenuFilter
      icon={CalendarDays}
      label={periodLabel(content.selectedPeriod, content, strings, locale, true)}
      isActive={content.selectedPeriod !== 'any'}
      onOpen={() => {
        events.handlePeriodMenuOpen()
      }}
      events={events}
    >
      {(pick) =>
        content.periodFilters.map((filter) => {
          const label = periodLabel(filter.period, content, strings, locale, false)
          const isUnappliedCustom = filter.period === 'custom' && !content.customRangeStart
          return (
            <DropdownMenuCheckboxItem
              key={filter.period}
              checked={filter.isSelected}
              onSelect={() => {
                pick(() => {
                  events.handlePeriodSelect(filter.period)
                })
              }}
            >
              {isUnappliedCustom ? label : `${label} (${String(filter.count)})`}
            </DropdownMenuCheckboxItem>
          )
        })
      }
    </MenuFilter>
  )
}

/** A color swatch toggle, faded when it marks nothing or another color is selected. */
function ColorToggle({
  filter,
  isAnyColorSelected,
  events,
}: {
  filter: AnnotationColorFilter
  isAnyColorSelected: boolean
  events: AnnotationsEvents
}) {
  const strings = useMessages().annotations
  const swatch = swatchColor(filter.color)
  const opacity = filter.isSelected ? 1 : filter.count === 0 ? 0.25 : isAnyColorSelected ? 0.45 : 1
  return (
    <button
      type="button"
      aria-pressed={filter.isSelected}
      aria-label={strings.colorFilter(colorName(filter.color, strings))}
      onClick={() => {
        events.handleColorFilterClick(filter.color.key)
      }}
      className="inline-flex size-9 items-center justify-center rounded-full outline-none focus-visible:ring-[3px] focus-visible:ring-ring/50"
    >
      <span
        aria-hidden
        style={{ opacity, borderColor: filter.isSelected ? swatch : 'transparent' }}
        className={cn('inline-flex rounded-full border-2', filter.isSelected && 'p-0.5')}
      >
        <span
          style={{ backgroundColor: swatch }}
          className={cn('inline-flex items-center justify-center rounded-full', filter.isSelected ? 'size-5' : 'size-6')}
        >
          {filter.isSelected && <Check className="size-3.5 text-black/65" />}
        </span>
      </span>
    </button>
  )
}

/** The filters above the list: the types, the book, the period and the highlight colors, and a way to clear them. */
export function AnnotationsFilterBar({ content, bookNames, events }: Props) {
  const strings = useMessages().annotations
  const isAnyColorSelected = content.colorFilters.some((filter) => filter.isSelected)
  return (
    <div className="flex flex-col gap-2">
      <TypeFilters content={content} events={events} />
      <div className="flex flex-wrap items-center gap-2">
        <BookFilter content={content} bookNames={bookNames} events={events} />
        <PeriodFilter content={content} events={events} />
        {content.colorFilters.length > 0 && (
          <div role="group" aria-label={strings.highlightColorSection} className="flex flex-wrap items-center">
            {content.colorFilters.map((filter) => (
              <ColorToggle
                key={filter.color.key}
                filter={filter}
                isAnyColorSelected={isAnyColorSelected}
                events={events}
              />
            ))}
          </div>
        )}
        {content.hasActiveFilters && (
          <Button
            size="sm"
            variant="ghost"
            className="text-primary hover:text-primary"
            onClick={() => {
              events.handleClearFilters()
            }}
          >
            {strings.clearFilters}
          </Button>
        )}
      </div>
    </div>
  )
}
