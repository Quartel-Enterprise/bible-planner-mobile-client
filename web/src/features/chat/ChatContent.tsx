import { BookOpen, History, SquarePen, Zap } from 'lucide-react'
import { useCallback, useEffect, useRef } from 'react'

import { LoadingState } from '@/components/LoadingState'
import { ScreenHeader } from '@/components/ScreenHeader'
import { Button } from '@/components/ui/button'
import { Dialog, DialogContent, DialogTitle } from '@/components/ui/dialog'
import { useMessages } from '@/i18n/I18nProvider'
import { cn } from '@/lib/utils'
import { useMediaQuery } from '@/lib/useMediaQuery'
import { useIsTopScreen } from '@/navigation/screenVisibility'
import { ChatComposer } from './ChatComposer'
import { ChatHistoryPane } from './ChatHistory'
import { ChatBubble, ChatFailureCard, ChatSuggestionList, ChatThinkingRow } from './ChatMessageViews'
import type { ChatEvents, ChatHistory, ChatState } from './model'
import { useFollowEnd } from './useFollowEnd'

/** From this width the history is a side panel next to the thread, as the Compose chat's sidebar layout. */
const WIDE_LAYOUT_QUERY = '(min-width: 840px)'

/** Which reading the chat knows about, or that it answers about any reading. */
function ChatContextPill({ contextLabel }: { contextLabel: string | null | undefined }) {
  const strings = useMessages().chat
  return (
    <p
      className={cn(
        'mx-auto flex w-full max-w-180 items-center gap-2 rounded-xl px-3 py-2 text-sm font-medium',
        contextLabel ? 'bg-primary/10 text-primary' : 'bg-muted text-muted-foreground',
      )}
    >
      {contextLabel ? <Zap aria-hidden className="size-4 shrink-0" /> : <BookOpen aria-hidden className="size-4 shrink-0" />}
      <span className="min-w-0">{contextLabel ? strings.contextLoaded(contextLabel) : strings.contextEmpty}</span>
    </p>
  )
}

/** The thread: the welcome, the messages, the question waiting for its answer, then what the assistant is doing. */
function ChatThread({ state, events, scrollRequests }: { state: ChatState; events: ChatEvents; scrollRequests: number }) {
  const strings = useMessages().chat
  const viewportRef = useRef<HTMLDivElement>(null)
  const contentRef = useRef<HTMLDivElement>(null)
  const scrollToBottom = useFollowEnd({
    viewportRef,
    contentRef,
    isAnswering: state.isAnswering,
    conversationId: state.activeConversationId,
    hasPendingQuestion: Boolean(state.pendingQuestion),
    firstMessageId: state.messages[0]?.id,
  })
  useEffect(() => {
    if (scrollRequests > 0) scrollToBottom()
  }, [scrollRequests, scrollToBottom])
  const retry = () => {
    events.handleRetryClick()
  }
  const suggest = (suggestion: string) => {
    events.handleSuggestionClick(suggestion)
  }
  return (
    <div ref={viewportRef} className="min-h-0 flex-1 overflow-y-auto" aria-busy={state.isAnswering}>
      <div ref={contentRef} className="mx-auto flex max-w-180 flex-col gap-3 p-4">
        <ChatBubble
          text={state.contextLabel ? strings.welcomeWithContext(state.contextLabel) : strings.welcomeGeneric}
          isFromUser={false}
          isStreaming={false}
        />
        {state.messages.map((message) =>
          message.isFailed ? (
            <ChatFailureCard key={message.id} kind="offline" cooldownSeconds={state.cooldownSeconds} onRetry={retry} />
          ) : (
            <ChatBubble
              key={message.id}
              text={message.text}
              isFromUser={message.isFromUser}
              isStreaming={message.isStreaming}
            />
          ),
        )}
        {state.pendingQuestion && <ChatBubble text={state.pendingQuestion} isFromUser isStreaming={false} />}
        {state.isThinking && <ChatThinkingRow />}
        {state.failure && <ChatFailureCard kind={state.failure} cooldownSeconds={state.cooldownSeconds} onRetry={retry} />}
        {state.showInitialSuggestions && <ChatSuggestionList suggestions={state.suggestions} onClick={suggest} />}
      </div>
    </div>
  )
}

/** The narrow layout's history, a sheet from the end edge that only sends the dismiss event when closed. */
function ChatHistorySheet({ history, events }: { history: ChatHistory; events: ChatEvents }) {
  const isTop = useIsTopScreen()
  const strings = useMessages().chat
  const dismiss = useCallback(() => {
    events.handleHistoryDismiss()
  }, [events])
  return (
    <Dialog
      open={history.isOpen && isTop}
      onOpenChange={(open) => {
        if (!open) dismiss()
      }}
    >
      <DialogContent
        aria-describedby={undefined}
        onEscapeKeyDown={(event) => {
          /*
           * Why: Radix hears Escape on the document before the field does, so the rename and the search, which Escape
           * cancels and clears, would close the sheet around them too.
           */
          const target = event.target
          if (target instanceof HTMLInputElement && (history.renamingId != null || target.value !== '')) {
            event.preventDefault()
          }
        }}
        className="inset-y-0 right-0 left-auto flex h-full w-80 max-w-[calc(100%-3rem)] translate-none flex-col gap-0 rounded-none p-0 sm:max-w-80"
      >
        {/* Why: names the dialog; the pane's heading is the visible title. */}
        <DialogTitle className="sr-only">{strings.conversations}</DialogTitle>
        <ChatHistoryPane history={history} events={events} onClose={dismiss} />
      </DialogContent>
    </Dialog>
  )
}

interface Props {
  /** null until the presenter's first state. */
  state: ChatState | null
  events: ChatEvents
  /** Counts ChatUiAction.ScrollToBottom, so the thread scrolls to its end on each one while it follows the end. */
  scrollRequests: number
  onBack: () => void
}

/*
 * Why: the AI study chat as the Compose one lays it out: on a wide window the history is a side panel and the header
 * offers a new conversation and the context; on a narrow one the header offers a new conversation and the history,
 * which opens as a sheet, and the context pill sits under it. The thread scrolls between the header and the composer.
 */
export function ChatContent({ state, events, scrollRequests, onBack }: Props) {
  const strings = useMessages().chat
  const isWide = useMediaQuery(WIDE_LAYOUT_QUERY)
  if (!state) {
    return (
      <>
        <ScreenHeader title={strings.title} backLabel={strings.back} onBack={onBack} />
        <LoadingState />
      </>
    )
  }
  const actions = isWide ? (
    <>
      <Button
        variant="outline"
        onClick={() => {
          events.handleNewConversationClick()
        }}
      >
        <SquarePen aria-hidden />
        {strings.newShort}
      </Button>
      {state.contextLabel && (
        <span className="max-w-60 truncate rounded-full bg-primary/10 px-3 py-1 text-xs font-medium text-primary">
          {strings.contextChip(state.contextLabel)}
        </span>
      )}
    </>
  ) : (
    <>
      <Button
        variant="ghost"
        size="icon"
        aria-label={strings.newConversation}
        onClick={() => {
          events.handleNewConversationClick()
        }}
      >
        <SquarePen aria-hidden />
      </Button>
      <Button
        variant="ghost"
        size="icon"
        aria-label={strings.conversations}
        onClick={() => {
          events.handleHistoryClick()
        }}
      >
        <History aria-hidden />
      </Button>
    </>
  )
  return (
    <div className="flex h-svh">
      {isWide && (
        <aside aria-label={strings.conversations} className="flex w-76 shrink-0 flex-col border-r bg-muted/40">
          <ChatHistoryPane history={state.history} events={events} />
        </aside>
      )}
      <div className="flex min-w-0 flex-1 flex-col">
        <ScreenHeader title={strings.title} backLabel={strings.back} onBack={onBack} actions={actions} />
        {!isWide && (
          <div className="px-3 pt-2">
            <ChatContextPill contextLabel={state.contextLabel} />
          </div>
        )}
        <ChatThread state={state} events={events} scrollRequests={scrollRequests} />
        <ChatComposer state={state} events={events} />
      </div>
      {!isWide && <ChatHistorySheet history={state.history} events={events} />}
    </div>
  )
}
