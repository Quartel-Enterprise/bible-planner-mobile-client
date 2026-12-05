import { Check, EllipsisVertical, MessagesSquare, Pencil, Plus, SearchX, Trash2, X } from 'lucide-react'
import { memo } from 'react'

import { SearchField } from '@/components/SearchField'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { useLocale, useMessages } from '@/i18n/I18nProvider'
import { useEchoedText } from '@/lib/useEchoedText'
import { cn } from '@/lib/utils'
import { groupTitle, relativeTimeText } from './format'
import type { ChatConversation, ChatHistory, ChatHistoryEvents } from './model'

/** The rename field, which keeps what the user types over the ViewModel's echoes. Enter confirms, Escape cancels. */
function RenameField({ history, events }: { history: ChatHistory; events: ChatHistoryEvents }) {
  const strings = useMessages().chat
  const [title, changeTitle] = useEchoedText(
    history,
    (state) => state.renameDraft,
    (text) => {
      events.handleRenameDraftChange(text)
    },
  )
  return (
    <form
      className="flex items-center gap-1"
      onSubmit={(event) => {
        event.preventDefault()
        events.handleRenameConfirm()
      }}
    >
      <Input
        aria-label={strings.rename}
        value={title}
        autoFocus
        onChange={(event) => {
          changeTitle(event.target.value)
        }}
        onKeyDown={(event) => {
          if (event.key !== 'Escape') return
          // Why: the history sheet around it stays open, as ChatHistorySheet's onEscapeKeyDown keeps it.
          event.preventDefault()
          events.handleRenameCancel()
        }}
      />
      <Button type="submit" variant="ghost" size="icon" aria-label={strings.confirmRename}>
        <Check aria-hidden />
      </Button>
      <Button
        type="button"
        variant="ghost"
        size="icon"
        aria-label={strings.cancel}
        onClick={() => {
          events.handleRenameCancel()
        }}
      >
        <X aria-hidden />
      </Button>
    </form>
  )
}

interface RowProps {
  conversation: ChatConversation
  history: ChatHistory
  events: ChatHistoryEvents
}

/*
 * Why: a conversation of the history, opened on a click; the open one is highlighted. Its options button opens its
 * rename and delete actions under it, and delete asks first, as the Compose row does.
 */
function ChatHistoryRow({ conversation, history, events }: RowProps) {
  const { chat: strings, releaseNotes } = useMessages()
  const locale = useLocale()
  const dates = releaseNotes.relativeDate
  const { id } = conversation
  const isRenaming = history.renamingId === id
  const isDeleting = history.deletingId === id
  const areActionsExpanded = history.expandedActionsId === id && !isRenaming && !isDeleting
  const time = relativeTimeText(conversation.relativeTime, strings, dates, locale)
  return (
    <li className={cn('flex flex-col gap-1 rounded-lg py-1 ps-2 pe-1', conversation.isActive && 'bg-muted')}>
      {isRenaming ? (
        <RenameField history={history} events={events} />
      ) : (
        <div className="flex items-center gap-1">
          <button
            type="button"
            aria-current={conversation.isActive ? 'true' : undefined}
            onClick={() => {
              events.handleConversationClick(id)
            }}
            className="flex min-w-0 flex-1 flex-col rounded-md px-1 py-0.5 text-left outline-none focus-visible:ring-[3px] focus-visible:ring-ring/50"
          >
            <span className="truncate text-[13px] leading-[18px] font-semibold">{conversation.title}</span>
            {conversation.preview && (
              <span className="truncate text-[13px] leading-[18px] text-muted-foreground">{conversation.preview}</span>
            )}
          </button>
          {time && <span className="shrink-0 text-xs text-muted-foreground">{time}</span>}
          <Button
            variant="ghost"
            size="icon"
            aria-label={strings.conversationOptions}
            aria-expanded={areActionsExpanded}
            onClick={() => {
              events.handleConversationActionsToggle(id)
            }}
          >
            <EllipsisVertical aria-hidden />
          </Button>
        </div>
      )}
      {areActionsExpanded && (
        <div className="flex gap-2 px-1 pb-1">
          <Button
            variant="secondary"
            size="sm"
            onClick={() => {
              events.handleRenameClick(id)
            }}
          >
            <Pencil aria-hidden />
            {strings.rename}
          </Button>
          <Button
            variant="secondary"
            size="sm"
            className="text-destructive hover:text-destructive"
            onClick={() => {
              events.handleDeleteClick(id)
            }}
          >
            <Trash2 aria-hidden />
            {strings.delete}
          </Button>
        </div>
      )}
      {isDeleting && (
        <div role="group" aria-label={strings.deleteConfirmation} className="flex items-center gap-2 rounded-lg bg-destructive/10 px-2.5 py-1">
          <span className="flex-1 text-sm">{strings.deleteConfirmation}</span>
          <Button
            variant="ghost"
            size="sm"
            onClick={() => {
              events.handleDeleteCancel()
            }}
          >
            {strings.cancel}
          </Button>
          <Button
            variant="destructive"
            size="sm"
            onClick={() => {
              events.handleDeleteConfirm()
            }}
          >
            {strings.delete}
          </Button>
        </div>
      )}
    </li>
  )
}

function EmptyHistory({ hasConversations }: { hasConversations: boolean }) {
  const strings = useMessages().chat
  if (hasConversations) {
    return (
      <p className="flex flex-col items-center gap-2 px-6 py-12 text-center text-sm text-muted-foreground">
        <SearchX aria-hidden className="size-8" />
        {strings.noConversationsFound}
      </p>
    )
  }
  return (
    <div className="flex flex-col items-center gap-2.5 px-6 py-12 text-center">
      <MessagesSquare aria-hidden className="size-10 text-muted-foreground" />
      <h3 className="text-sm font-semibold">{strings.noConversationsTitle}</h3>
      <p className="text-sm text-muted-foreground">{strings.noConversationsBody}</p>
    </div>
  )
}

interface PaneProps {
  history: ChatHistory
  events: ChatHistoryEvents
  /** The sheet's close button; the side panel has none, nor a new conversation button. */
  onClose?: () => void
}

/**
 * The conversation history: a search and the conversations grouped by day or month. The side panel of a wide window
 * and the narrow layout's sheet both draw it; the sheet adds a new conversation and a close button, which the side
 * panel leaves to the chat's heading. Memoized, since ChatPresenter hands the same
 * history object back while it is unchanged, so an answer's tokens don't redraw every row.
 */
export const ChatHistoryPane = memo(function ChatHistoryPane({ history, events, onClose }: PaneProps) {
  const strings = useMessages().chat
  const locale = useLocale()
  // Why: read once per render for every section; a month of this year doesn't name its year.
  const currentYear = new Date().getFullYear()
  return (
    <div className="flex min-h-0 flex-1 flex-col gap-2">
      <div className={cn('flex items-center gap-1', onClose && 'px-4 pt-3')}>
        <h2 className="flex-1 text-base leading-6 font-semibold">
          {strings.conversations}
        </h2>
        {/* Why: beside the thread, the chat's heading already offers a new conversation. */}
        {onClose && (
          <>
            <Button
              variant="ghost"
              size="icon"
              aria-label={strings.newConversation}
              onClick={() => {
                events.handleNewConversationClick()
              }}
            >
              <Plus aria-hidden />
            </Button>
            <Button variant="ghost" size="icon" aria-label={strings.close} onClick={onClose}>
              <X aria-hidden />
            </Button>
          </>
        )}
      </div>
      <div className={cn('flex', onClose && 'px-4')}>
        <SearchField
          initialQuery={history.query}
          label={strings.searchConversations}
          placeholder={strings.searchConversations}
          clearLabel={strings.clearSearch}
          onQueryChange={(query) => {
            events.handleHistoryQueryChange(query)
          }}
          onClear={() => {
            events.handleHistoryQueryChange('')
          }}
        />
      </div>
      <div className={cn('min-h-0 flex-1 overflow-y-auto pb-2', onClose && 'px-2 pb-6')}>
        {history.groups.length === 0 ? (
          <EmptyHistory hasConversations={history.hasConversations} />
        ) : (
          history.groups.map((group) => {
            const title = groupTitle(group, strings, locale, currentYear)
            return (
              <section key={`${group.bucket}-${String(group.month)}-${String(group.year)}`} aria-label={title}>
                <h3 className="px-3 pt-3 pb-1 text-xs font-bold tracking-wide text-muted-foreground">{title}</h3>
                <ul className="flex flex-col gap-0.5">
                  {group.conversations.map((conversation) => (
                    <ChatHistoryRow key={conversation.id} conversation={conversation} history={history} events={events} />
                  ))}
                </ul>
              </section>
            )
          })
        )}
      </div>
    </div>
  )
})
