import { BookOpen, History, Sparkles, SquarePen, Zap } from 'lucide-react'
import { useCallback, useEffect, useRef } from 'react'

import { FrameHeader } from '@/components/FrameHeader'
import { LoadingState } from '@/components/LoadingState'
import { ScreenBreadcrumb } from '@/components/ScreenBreadcrumb'
import { SkeletonBlock } from '@/components/SkeletonBlock'
import { Button } from '@/components/ui/button'
import { Dialog, DialogContent, DialogTitle } from '@/components/ui/dialog'
import { useMessages } from '@/i18n/I18nProvider'
import { cn } from '@/lib/utils'
import { useMediaQuery } from '@/lib/useMediaQuery'
import { useScreenLabel } from '@/navigation/screenPath'
import { useIsTopScreen } from '@/navigation/screenVisibility'
import { ChatComposer } from './ChatComposer'
import { ChatHistoryPane } from './ChatHistory'
import { ChatBubble, ChatFailureCard, ChatSuggestionList, ChatThinkingRow } from './ChatMessageViews'
import type { ChatEvents, ChatHistory, ChatState } from './model'
import { useFollowEnd } from './useFollowEnd'

/** From this width the history is a side panel next to the thread, as the Compose chat's sidebar layout. */
const WIDE_LAYOUT_QUERY = '(min-width: 840px)'

/** The reading column the thread, the context pill and the composer share. */
const COLUMN = 'mx-auto w-full max-w-[680px]'

/*
 * Why: which reading the chat knows about, or that it answers about any reading. A neutral pill either way, so the
 * composer's button stays the chat's only accent.
 */
function ChatContextPill({ contextLabel }: { contextLabel: string | null | undefined }) {
  const strings = useMessages().chat
  return (
    <p
      className={cn(
        COLUMN,
        'flex items-start gap-1.5 rounded-xl bg-muted px-3 py-1.5 text-[13px] leading-[18px] text-muted-foreground',
      )}
    >
      {contextLabel ? (
        <Zap aria-hidden className="mt-0.5 size-3.5 shrink-0" />
      ) : (
        <BookOpen aria-hidden className="mt-0.5 size-3.5 shrink-0" />
      )}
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
    <div ref={viewportRef} className="-mx-4 min-h-0 flex-1 overflow-y-auto px-4" aria-busy={state.isAnswering}>
      <div ref={contentRef} className={cn(COLUMN, 'flex flex-col gap-3 py-3')}>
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

/** The chat's title, with the reading it knows about on a wide window, then a new conversation and the history. */
function ChatHeading({ state, events, isWide }: { state: ChatState; events: ChatEvents; isWide: boolean }) {
  const strings = useMessages().chat
  return (
    <div className="flex items-center gap-2.5">
      <Sparkles aria-hidden className="size-5 shrink-0 text-primary" />
      <h1 className="text-xl leading-7 font-semibold tracking-tight">{strings.title}</h1>
      {isWide && state.contextLabel && (
        <span className="flex min-w-0 items-center gap-1.5 rounded-full bg-muted px-3 py-1 text-[13px] leading-[18px] text-muted-foreground">
          <Zap aria-hidden className="size-3.5 shrink-0" />
          <span className="truncate">{strings.contextChip(state.contextLabel)}</span>
        </span>
      )}
      <span className="flex-1" />
      {/* Why: the short label fits a phone; the full one names the button for screen readers. */}
      <Button
        variant="outline"
        aria-label={strings.newConversation}
        onClick={() => {
          events.handleNewConversationClick()
        }}
      >
        <SquarePen aria-hidden />
        {strings.newShort}
      </Button>
      {!isWide && (
        <Button
          variant="outline"
          size="icon"
          aria-label={strings.conversations}
          onClick={() => {
            events.handleHistoryClick()
          }}
        >
          <History aria-hidden />
        </Button>
      )}
    </div>
  )
}

/*
 * Why: the chat fills what the frame leaves of the window instead of growing the page, so the thread scrolls between
 * the heading and the composer, which stays in view: the window's height less the breadcrumb's bar (FrameHeader's fixed
 * 3.5rem, rather than --header-height, which still holds the screen below's header until this one's effect measures),
 * and what the frame's panel takes around it from the tablet up (--frame-inset, which the frame sets). The phone's
 * bottom navigation is hidden under the chat, as under the reader, so the composer has the whole height: a phone on
 * its side has too little for both.
 */
const FILL_FRAME = 'h-[calc(100dvh-3.5rem-var(--frame-inset,0px))]'

interface Props {
  /** null until the presenter's first state. */
  state: ChatState | null
  /** null until the presenter exists, when there is nothing to send events to. */
  events: ChatEvents | null
  /** Counts ChatUiAction.ScrollToBottom, so the thread scrolls to its end on each one while it follows the end. */
  scrollRequests: number
  onBack: () => void
}

/*
 * Why: the AI study chat inside the app's frame, laid out as the Compose one: on a wide window the history is a column
 * beside the thread and the heading shows the context; on a narrow one the heading offers the history, which opens as
 * a sheet, and the context pill sits under it. The thread scrolls between the heading and the composer.
 */
export function ChatContent({ state, events, scrollRequests, onBack }: Props) {
  const strings = useMessages().chat
  const isWide = useMediaQuery(WIDE_LAYOUT_QUERY)
  // Why: a screen the chat opens (the paywall) names it, and going back one screen sends the chat's own back.
  useScreenLabel(strings.title, onBack)
  return (
    <>
      <FrameHeader>
        <ScreenBreadcrumb current={strings.title} />
      </FrameHeader>
      {/* Why: the history is a landmark of its own beside the main one, not inside it. */}
      <div className={cn(FILL_FRAME, 'flex gap-6 px-4 pt-4 md:px-6 md:pt-6 lg:px-8')}>
        {state && events && isWide && (
          <aside aria-label={strings.conversations} className="flex w-76 shrink-0 flex-col pb-6">
            <ChatHistoryPane history={state.history} events={events} />
          </aside>
        )}
        <main className="flex min-w-0 flex-1 flex-col gap-2">
          {state && events ? (
            <>
              <ChatHeading state={state} events={events} isWide={isWide} />
              {!isWide && <ChatContextPill contextLabel={state.contextLabel} />}
              <ChatThread state={state} events={events} scrollRequests={scrollRequests} />
              <ChatComposer state={state} events={events} />
            </>
          ) : (
            <div className={cn(COLUMN, 'flex flex-col gap-3')}>
              <LoadingState isVisuallyHidden />
              <SkeletonBlock className="h-7 w-36" />
              <SkeletonBlock className="h-16 w-4/5 rounded-2xl" />
              <SkeletonBlock className="h-10 w-2/5 self-end rounded-2xl" />
            </div>
          )}
        </main>
        {state && events && !isWide && <ChatHistorySheet history={state.history} events={events} />}
      </div>
    </>
  )
}
