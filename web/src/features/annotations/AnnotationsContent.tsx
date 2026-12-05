import { FunnelX, Highlighter, SearchX } from 'lucide-react'
import { useId, useState } from 'react'

import { FrameHeader } from '@/components/FrameHeader'
import { LoadingState } from '@/components/LoadingState'
import { ScreenBreadcrumb } from '@/components/ScreenBreadcrumb'
import { SearchField } from '@/components/SearchField'
import { Button } from '@/components/ui/button'
import { useLocale, useMessages } from '@/i18n/I18nProvider'
import { useScreenLabel } from '@/navigation/screenPath'
import { AnnotationItemRow } from './AnnotationItemRow'
import { AnnotationsFilterBar } from './AnnotationsFilterBar'
import { CustomRangeDialog, RemoveAnnotationDialog } from './AnnotationsDialogs'
import { groupTitle, passageTitle } from './format'
import type {
  AnnotationGroup,
  AnnotationsContent as Content,
  AnnotationsEvents,
  AnnotationsState,
  BookNames,
  OtherVersionAnnotations,
} from './model'

/** The versions with marks of their own, each with a way to switch to it. */
function OtherVersionsCard({
  otherVersions,
  isEmptyState,
  events,
}: {
  otherVersions: readonly OtherVersionAnnotations[]
  isEmptyState: boolean
  events: AnnotationsEvents
}) {
  const strings = useMessages().annotations
  return (
    <ul className="w-full divide-y rounded-xl border bg-card px-4 py-1 text-card-foreground">
      {otherVersions.map((otherVersion) => (
        <li key={otherVersion.bibleVersionId} className="flex items-center gap-2 py-2">
          <span className="flex-1 text-sm">
            {strings.otherVersionCount(otherVersion.count, otherVersion.versionAbbreviation)}
          </span>
          <Button
            variant="outline"
            size="sm"
            onClick={() => {
              events.handleUseVersionClick(otherVersion.bibleVersionId, isEmptyState)
            }}
          >
            {strings.useVersion(otherVersion.versionAbbreviation)}
          </Button>
        </li>
      ))}
    </ul>
  )
}

/** Nothing marked in this version: how to mark a verse, or the versions that have marks. */
function EmptyContent({ content, events }: { content: Content; events: AnnotationsEvents }) {
  const strings = useMessages().annotations
  const hasOtherVersions = content.otherVersions.length > 0
  return (
    <div className="mx-auto flex max-w-md flex-col items-center gap-2.5 px-2 py-16 text-center">
      <span aria-hidden className="flex size-18 items-center justify-center rounded-full bg-muted text-muted-foreground">
        <Highlighter className="size-8" />
      </span>
      <h2 className="mt-1.5 text-lg font-semibold">
        {hasOtherVersions ? strings.otherVersionsEmptyTitle : strings.emptyTitle}
      </h2>
      <p className="text-sm text-muted-foreground">
        {hasOtherVersions ? strings.otherVersionsEmptyBody : strings.emptyBody}
      </p>
      {hasOtherVersions && (
        <div className="mt-3 w-full">
          <OtherVersionsCard otherVersions={content.otherVersions} isEmptyState events={events} />
        </div>
      )}
    </div>
  )
}

/** No passage matches the search or the filters, with a way to clear them. */
function NoResultsContent({ query, onClearFilters }: { query: string; onClearFilters: () => void }) {
  const strings = useMessages().annotations
  const Icon = query === '' ? FunnelX : SearchX
  return (
    <div className="mx-auto flex max-w-sm flex-col items-center gap-2 px-2 py-14 text-center">
      <Icon aria-hidden className="size-9 text-muted-foreground" />
      <h2 className="font-semibold">{query === '' ? strings.noResultsTitle : strings.noResultsQuery(query)}</h2>
      <p className="text-sm text-muted-foreground">
        {query === '' ? strings.noResultsFiltersHint : strings.noResultsQueryHint}
      </p>
      <Button variant="outline" onClick={onClearFilters}>
        {strings.noResultsClear}
      </Button>
    </div>
  )
}

function GroupSection({
  group,
  bookNames,
  events,
}: {
  group: AnnotationGroup
  bookNames: BookNames
  events: AnnotationsEvents
}) {
  const strings = useMessages().annotations
  const locale = useLocale()
  const titleId = useId()
  return (
    <section aria-labelledby={titleId} className="overflow-hidden rounded-xl border bg-card text-card-foreground">
      <h2 id={titleId} className="px-4 pt-4 pb-2.5 text-base leading-6 font-semibold">
        {groupTitle(group, strings, locale)}
      </h2>
      <ul className="divide-y border-t">
        {group.items.map((item) => (
          <AnnotationItemRow key={item.key} item={item} bookNames={bookNames} events={events} />
        ))}
      </ul>
    </section>
  )
}

function LoadedContent({
  state,
  content,
  bookNames,
  events,
}: {
  state: AnnotationsState
  content: Content
  bookNames: BookNames
  events: AnnotationsEvents
}) {
  const strings = useMessages().annotations
  const [searchFieldKey, setSearchFieldKey] = useState(0)
  if (content.totalCount === 0) return <EmptyContent content={content} events={events} />
  /*
   * Why: clearing the filters clears the ViewModel's query too, which the search field keeps on its own, so the field
   * starts over empty instead of still showing what was typed.
   */
  const clearFilters = () => {
    setSearchFieldKey((key) => key + 1)
    events.handleClearFilters()
  }
  return (
    <div className="flex flex-col gap-5">
      <SearchField
        key={searchFieldKey}
        initialQuery={searchFieldKey === 0 ? state.searchQuery : ''}
        label={strings.search}
        placeholder={strings.searchPlaceholder}
        clearLabel={strings.clearSearch}
        onQueryChange={(query) => {
          events.handleSearchQueryChange(query)
        }}
        onClear={() => {
          events.handleSearchClear()
        }}
      />
      <AnnotationsFilterBar content={content} bookNames={bookNames} events={events} onClearFilters={clearFilters} />
      {content.shownCount === 0 ? (
        <NoResultsContent query={state.searchQuery.trim()} onClearFilters={clearFilters} />
      ) : (
        <>
          {content.otherVersions.length > 0 && (
            <OtherVersionsCard otherVersions={content.otherVersions} isEmptyState={false} events={events} />
          )}
          {content.groups.map((group) => (
            <GroupSection
              key={`${group.label}-${String(group.month ?? 0)}-${String(group.year ?? 0)}`}
              group={group}
              bookNames={bookNames}
              events={events}
            />
          ))}
        </>
      )}
    </div>
  )
}

interface Props {
  /** null until the presenter's first state. */
  state: AnnotationsState | null
  bookNames: BookNames
  /** null until the presenter exists, when there is nothing to send events to. */
  events: AnnotationsEvents | null
}

/**
 * The user's highlights, saved verses and notes, inside the app's frame: grouped by when they were marked, with a
 * search, the filters and, while the ViewModel shows them, the custom range picker and the removal confirmation. The
 * screen has no accent of its own (no filled button, neutral filters), so the highlights' colors, which are content,
 * are the only strong ones.
 */
export function AnnotationsContent({ state, bookNames, events }: Props) {
  const strings = useMessages().annotations
  const content = state?.content ?? null
  const pending = state?.pendingRemoval ?? null
  /*
   * Why: going back one screen, from the breadcrumb or from a tab, sends the screen's own back, which is tracked.
   * Before the presenter exists there is no ViewModel to hear it, so the screen leaves no back and the app pops it.
   */
  const leave = events
    ? () => {
        events.handleBackClick()
      }
    : undefined
  useScreenLabel(strings.title, leave)
  return (
    <>
      <FrameHeader>
        <ScreenBreadcrumb current={strings.title} />
        {content && content.shownCount > 0 && (
          <span className="ms-auto shrink-0 text-sm text-muted-foreground tabular-nums">
            {strings.itemCount(content.shownCount)}
          </span>
        )}
      </FrameHeader>
      <main className="mx-auto w-full max-w-3xl p-4 md:p-6 lg:px-8">
        {/* Why: the breadcrumb shows the screen's name; the heading keeps it for screen readers. */}
        <h1 className="sr-only">{strings.title}</h1>
        {state && content && events ? (
          <LoadedContent state={state} content={content} bookNames={bookNames} events={events} />
        ) : (
          <LoadingState />
        )}
      </main>
      {content && events && (
        <CustomRangeDialog content={content} isOpen={state?.isCustomRangePickerOpen ?? false} events={events} />
      )}
      {pending && events && (
        <RemoveAnnotationDialog key={pending.key} passage={passageTitle(pending, bookNames)} events={events} />
      )}
    </>
  )
}
