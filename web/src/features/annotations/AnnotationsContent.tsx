import { FunnelX, Highlighter, SearchX } from 'lucide-react'
import { useId, useState } from 'react'

import { LoadingState } from '@/components/LoadingState'
import { ScreenHeader } from '@/components/ScreenHeader'
import { SearchField } from '@/components/SearchField'
import { Button } from '@/components/ui/button'
import { useLocale, useMessages } from '@/i18n/I18nProvider'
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
    <ul className="w-full divide-y divide-secondary-foreground/10 rounded-2xl bg-secondary px-4 py-1 text-secondary-foreground">
      {otherVersions.map((otherVersion) => (
        <li key={otherVersion.bibleVersionId} className="flex items-center gap-2 py-1">
          <span className="flex-1 text-sm">
            {strings.otherVersionCount(otherVersion.count, otherVersion.versionAbbreviation)}
          </span>
          <Button
            variant="ghost"
            size="sm"
            className="text-primary hover:text-primary"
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
      <span aria-hidden className="flex size-18 items-center justify-center rounded-full bg-primary/12 text-primary">
        <Highlighter className="size-8" />
      </span>
      <h2 className="mt-1.5 text-lg font-bold">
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
      <Button variant="ghost" className="text-primary hover:text-primary" onClick={onClearFilters}>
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
    <section aria-labelledby={titleId} className="flex flex-col gap-2">
      <h2 id={titleId} className="px-1 text-sm font-semibold text-muted-foreground">
        {groupTitle(group, strings, locale)}
      </h2>
      <ul className="divide-y overflow-hidden rounded-xl border bg-card text-card-foreground">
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
    <div className="flex flex-col gap-4">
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
  events: AnnotationsEvents
}

/**
 * The user's highlights, saved verses and notes, grouped by when they were marked, with a search, the filters and,
 * while the ViewModel shows them, the custom range picker and the removal confirmation.
 */
export function AnnotationsContent({ state, bookNames, events }: Props) {
  const strings = useMessages().annotations
  const content = state?.content ?? null
  const pending = state?.pendingRemoval ?? null
  return (
    <>
      <ScreenHeader
        title={strings.title}
        backLabel={strings.back}
        onBack={() => {
          events.handleBackClick()
        }}
        actions={
          content && content.shownCount > 0 ? (
            <span className="shrink-0 px-2 text-sm text-muted-foreground tabular-nums">
              {strings.itemCount(content.shownCount)}
            </span>
          ) : undefined
        }
      />
      <main className="mx-auto max-w-3xl px-4 pt-4 pb-8">
        {state && content ? (
          <LoadedContent state={state} content={content} bookNames={bookNames} events={events} />
        ) : (
          <LoadingState />
        )}
      </main>
      {content && (
        <CustomRangeDialog content={content} isOpen={state?.isCustomRangePickerOpen ?? false} events={events} />
      )}
      {pending && (
        <RemoveAnnotationDialog key={pending.key} passage={passageTitle(pending, bookNames)} events={events} />
      )}
    </>
  )
}
