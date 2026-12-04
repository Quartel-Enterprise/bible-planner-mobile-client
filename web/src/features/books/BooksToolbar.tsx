import {
  ArrowDownZA,
  ArrowUpAZ,
  Circle,
  CircleCheck,
  Heart,
  LayoutGrid,
  List,
  ListFilter,
  SlidersHorizontal,
  type LucideIcon,
} from 'lucide-react'
import { useId } from 'react'

import { SearchField } from '@/components/SearchField'
import { Button } from '@/components/ui/button'
import {
  DropdownMenu,
  DropdownMenuCheckboxItem,
  DropdownMenuContent,
  DropdownMenuGroup,
  DropdownMenuLabel,
  DropdownMenuRadioGroup,
  DropdownMenuRadioItem,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu'
import { useScreenOverlay } from '@/navigation/screenVisibility'
import { useMessages } from '@/i18n/I18nProvider'
import type { BookFilterKey, BookLayoutKey, BookSortKey } from '@/i18n/messages'
import { labelOf } from '@/lib/format'
import type { BooksEvents, BooksState } from './model'

const filterIcons: Record<BookFilterKey, LucideIcon> = {
  only_read: CircleCheck,
  only_unread: Circle,
  favorites: Heart,
}

const layoutIcons: Record<BookLayoutKey, LucideIcon> = {
  list: List,
  grid: LayoutGrid,
}

const sortIcons: Record<BookSortKey, LucideIcon> = {
  alphabetical_ascending: ArrowUpAZ,
  alphabetical_descending: ArrowDownZA,
}

function iconOf(icons: Record<string, LucideIcon>, key: string): LucideIcon | null {
  return icons[key] ?? null
}

const layoutKeys: readonly BookLayoutKey[] = ['list', 'grid']
const sortKeys: readonly BookSortKey[] = ['alphabetical_ascending', 'alphabetical_descending']

function BooksSearchField({ initialQuery, events }: { initialQuery: string; events: BooksEvents }) {
  const strings = useMessages().books
  return (
    <SearchField
      initialQuery={initialQuery}
      label={strings.search}
      placeholder={strings.searchPlaceholder}
      clearLabel={strings.clearSearch}
      onQueryChange={(query) => {
        events.handleSearchQueryChange(query)
      }}
      onClear={() => {
        events.handleClearSearch()
      }}
    />
  )
}

/*
 * A menu button, on the secondary surface while what it opens is in effect: its icon alone, or with its name beside it
 * where the books have room (not on a phone, nor beside an open book); the name is always its accessible name.
 */
function MenuButton({
  icon: Icon,
  label,
  isActive,
  isIconOnly,
}: {
  icon: LucideIcon
  label: string
  isActive: boolean
  isIconOnly: boolean
}) {
  return (
    <DropdownMenuTrigger asChild>
      <Button
        variant={isActive ? 'secondary' : 'outline'}
        size={isIconOnly ? 'icon' : 'default'}
        className={isActive ? undefined : 'bg-background'}
      >
        <Icon aria-hidden />
        <span className={isIconOnly ? 'sr-only' : 'sr-only @books:not-sr-only'}>{label}</span>
      </Button>
    </DropdownMenuTrigger>
  )
}

/** Read, unread and favorites, each toggled on its own; read and unread exclude each other in the ViewModel. */
function FilterMenu({ state, events }: { state: BooksState; events: BooksEvents }) {
  const strings = useMessages().books
  const isFiltering = state.filters.some((filter) => filter.isSelected)
  const menu = useScreenOverlay((isOpen) => {
    events.handleFilterMenuOpenChange(isOpen)
  })
  return (
    <DropdownMenu {...menu}>
      <MenuButton icon={ListFilter} label={strings.filter} isActive={isFiltering} isIconOnly={false} />
      <DropdownMenuContent align="end">
        <DropdownMenuGroup aria-label={strings.filter}>
          {state.filters.map((filter) => {
            const Icon = iconOf(filterIcons, filter.type)
            return (
              <DropdownMenuCheckboxItem
                key={filter.type}
                checked={filter.isSelected}
                onCheckedChange={() => {
                  events.handleFilterToggle(filter.type)
                }}
              >
                {Icon && <Icon aria-hidden />}
                {labelOf(strings.filterOptions, filter.type)}
              </DropdownMenuCheckboxItem>
            )
          })}
        </DropdownMenuGroup>
      </DropdownMenuContent>
    </DropdownMenu>
  )
}

/** The layout (list or grid) and the sort order; picking the selected order again goes back to the Bible's order. */
function ViewOptionsMenu({ state, events }: { state: BooksState; events: BooksEvents }) {
  const strings = useMessages().books
  const layoutLabelId = useId()
  const sortLabelId = useId()
  const menu = useScreenOverlay((isOpen) => {
    events.handleSortMenuOpenChange(isOpen)
  })
  return (
    <DropdownMenu {...menu}>
      <MenuButton icon={SlidersHorizontal} label={strings.viewOptions} isActive={state.sortOrder != null} isIconOnly />
      <DropdownMenuContent align="end" className="min-w-52">
        <DropdownMenuLabel id={layoutLabelId}>{strings.layout}</DropdownMenuLabel>
        <DropdownMenuRadioGroup
          aria-labelledby={layoutLabelId}
          value={state.layout}
          onValueChange={(layout) => {
            if (layout !== state.layout) events.handleLayoutSelect(layout)
          }}
        >
          {layoutKeys.map((key) => {
            const Icon = layoutIcons[key]
            return (
              <DropdownMenuRadioItem key={key} value={key}>
                <Icon aria-hidden />
                {strings.layoutOptions[key]}
              </DropdownMenuRadioItem>
            )
          })}
        </DropdownMenuRadioGroup>
        <DropdownMenuSeparator />
        <DropdownMenuLabel id={sortLabelId}>{strings.sortBy}</DropdownMenuLabel>
        <DropdownMenuGroup aria-labelledby={sortLabelId}>
          {sortKeys.map((key) => {
            const Icon = sortIcons[key]
            return (
              <DropdownMenuCheckboxItem
                key={key}
                checked={state.sortOrder === key}
                onCheckedChange={() => {
                  events.handleSortOrderSelect(key)
                }}
              >
                <Icon aria-hidden />
                {strings.sortOptions[key]}
              </DropdownMenuCheckboxItem>
            )
          })}
        </DropdownMenuGroup>
      </DropdownMenuContent>
    </DropdownMenu>
  )
}

/** The search field and the filter and view options menus above the books. */
export function BooksToolbar({ state, events }: { state: BooksState; events: BooksEvents }) {
  return (
    <div className="flex items-center gap-2">
      <BooksSearchField initialQuery={state.searchQuery} events={events} />
      <FilterMenu state={state} events={events} />
      <ViewOptionsMenu state={state} events={events} />
    </div>
  )
}
