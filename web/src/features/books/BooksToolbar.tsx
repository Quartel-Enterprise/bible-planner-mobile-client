import {
  ArrowDownZA,
  ArrowUpAZ,
  Circle,
  CircleCheck,
  Heart,
  LayoutGrid,
  List,
  ListFilter,
  Search,
  SlidersHorizontal,
  X,
  type LucideIcon,
} from 'lucide-react'
import { useId, useRef, useState } from 'react'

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
import { Input } from '@/components/ui/input'
import { useScreenOverlay } from '@/navigation/screenVisibility'
import { useMessages } from '@/i18n/I18nProvider'
import type { BookFilterKey, BookLayoutKey, BookSortKey } from '@/i18n/messages'
import type { BooksEvents, BooksState } from './model'

/** The text of a key the presenter gives, or the key itself for one this app doesn't know yet. */
function labelOf<K extends string>(labels: Record<K, string>, key: string): string {
  return key in labels ? labels[key as K] : key
}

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

/*
 * Why: the field keeps what was typed itself, since the ViewModel's query comes back a moment later and a controlled
 * input fed from it would move the caret. Escape clears it, like the field's clear button.
 */
function SearchField({ initialQuery, events }: { initialQuery: string; events: BooksEvents }) {
  const strings = useMessages().books
  const [query, setQuery] = useState(initialQuery)
  const inputRef = useRef<HTMLInputElement>(null)
  const clear = () => {
    setQuery('')
    events.handleClearSearch()
  }
  return (
    <div role="search" className="relative min-w-0 flex-1">
      <Search aria-hidden className="pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2 text-muted-foreground" />
      <Input
        ref={inputRef}
        type="search"
        aria-label={strings.search}
        placeholder={strings.searchPlaceholder}
        value={query}
        onChange={(event) => {
          setQuery(event.target.value)
          events.handleSearchQueryChange(event.target.value)
        }}
        onKeyDown={(event) => {
          if (event.key === 'Escape' && query) {
            event.preventDefault()
            clear()
          }
        }}
        className="bg-background pr-9 pl-9 [&::-webkit-search-cancel-button]:hidden"
      />
      {query && (
        <button
          type="button"
          aria-label={strings.clearSearch}
          onClick={() => {
            clear()
            inputRef.current?.focus()
          }}
          className="absolute top-1/2 right-1 inline-flex size-7 -translate-y-1/2 items-center justify-center rounded-full text-muted-foreground outline-none hover:bg-accent focus-visible:ring-[3px] focus-visible:ring-ring/50"
        >
          <X aria-hidden className="size-4" />
        </button>
      )}
    </div>
  )
}

/** A menu button: its icon, and its name beside it where there is room (always its accessible name). */
function MenuButton({ icon: Icon, label, isActive }: { icon: LucideIcon; label: string; isActive?: boolean }) {
  return (
    <DropdownMenuTrigger asChild>
      <Button variant={isActive ? 'secondary' : 'outline'} className={isActive ? undefined : 'bg-background'}>
        <Icon aria-hidden />
        <span className="sr-only sm:not-sr-only">{label}</span>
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
      <MenuButton icon={ListFilter} label={strings.filter} isActive={isFiltering} />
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
      <MenuButton icon={SlidersHorizontal} label={strings.viewOptions} />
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
      <SearchField initialQuery={state.searchQuery} events={events} />
      <FilterMenu state={state} events={events} />
      <ViewOptionsMenu state={state} events={events} />
    </div>
  )
}
