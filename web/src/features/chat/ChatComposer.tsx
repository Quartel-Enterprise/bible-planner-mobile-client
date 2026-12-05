import { ArrowUp, ChevronDown, Hourglass, Lightbulb, Lock, Zap } from 'lucide-react'
import { useId } from 'react'

import { Button } from '@/components/ui/button'
import { Textarea } from '@/components/ui/textarea'
import { useMessages } from '@/i18n/I18nProvider'
import { useEchoedText } from '@/lib/useEchoedText'
import { cn } from '@/lib/utils'
import { canSend } from './format'
import { ChatSuggestionButton } from './ChatMessageViews'
import type { ChatEvents, ChatState } from './model'

/** Up to this many suggestions show without scrolling in the open suggestion bar; more scroll inside it. */
const ROWS_WITHOUT_SCROLLING = 3

/** The suggestions left once the thread has messages, folded into one row that opens on a click. */
function ChatSuggestionBar({ state, events }: { state: ChatState; events: ChatEvents }) {
  const strings = useMessages().chat
  const listId = useId()
  const { suggestions, isSuggestionBarExpanded: isExpanded } = state
  return (
    <div className="flex flex-col gap-2 rounded-xl border bg-card px-3.5 py-2.5">
      <button
        type="button"
        aria-expanded={isExpanded}
        aria-controls={listId}
        title={isExpanded ? strings.collapse : strings.expand}
        onClick={() => {
          events.handleSuggestionBarToggle()
        }}
        className="flex items-center gap-2 rounded-md text-left text-sm font-semibold outline-none focus-visible:ring-[3px] focus-visible:ring-ring/50"
      >
        <Lightbulb aria-hidden className="size-4 text-muted-foreground" />
        <span className="flex-1">{strings.suggestionBar(suggestions.length)}</span>
        <ChevronDown aria-hidden className={cn('size-4 text-muted-foreground transition-transform', isExpanded && 'rotate-180')} />
      </button>
      {isExpanded && (
        <div
          id={listId}
          className={cn('flex flex-col gap-1.5', suggestions.length > ROWS_WITHOUT_SCROLLING && 'max-h-48 overflow-y-auto')}
        >
          {suggestions.map((suggestion) => (
            <ChatSuggestionButton
              key={suggestion}
              suggestion={suggestion}
              onClick={(text) => {
                events.handleSuggestionClick(text)
              }}
            />
          ))}
        </div>
      )}
    </div>
  )
}

/** The field and its send button: Enter sends, Shift+Enter starts a new line. */
function ChatInputRow({ state, events }: { state: ChatState; events: ChatEvents }) {
  const strings = useMessages().chat
  const [input, changeInput] = useEchoedText(
    state,
    (chat) => chat.input,
    (text) => {
      events.handleInputChange(text)
    },
  )
  const isSendable = canSend(input, state.isAnswering)
  const placeholder = state.contextLabel
    ? strings.inputPlaceholderWithContext(state.contextLabel)
    : strings.inputPlaceholderGeneric
  return (
    <form
      className="flex items-end gap-2"
      onSubmit={(event) => {
        event.preventDefault()
        if (isSendable) events.handleSendClick()
      }}
    >
      <Textarea
        aria-label={placeholder}
        placeholder={placeholder}
        rows={1}
        value={input}
        onChange={(event) => {
          changeInput(event.target.value)
        }}
        onKeyDown={(event) => {
          if (event.key !== 'Enter' || event.shiftKey || event.nativeEvent.isComposing) return
          event.preventDefault()
          event.currentTarget.form?.requestSubmit()
        }}
        className="max-h-[120px] min-h-10 resize-none rounded-[20px] px-4 text-[15px] md:text-[15px]"
      />
      <Button type="submit" size="icon" aria-label={strings.send} disabled={!isSendable} className="size-10">
        <ArrowUp aria-hidden className="size-5" />
      </Button>
    </form>
  )
}

/*
 * Why: the bar under the thread, as on the other UIs: the suggestion bar once the thread has messages, then the field
 * and its send button, the wait after too many questions in a row, or the subscribe button once the free questions run
 * out; and the free questions left.
 */
export function ChatComposer({ state, events }: { state: ChatState; events: ChatEvents }) {
  const strings = useMessages().chat
  const isLocked = state.inputMode === 'locked'
  return (
    <div className="pt-2 pb-3 md:pb-4">
      <div className="mx-auto flex w-full max-w-[680px] flex-col gap-2">
        {state.showSuggestionBar && <ChatSuggestionBar state={state} events={events} />}
        {state.inputMode === 'cooldown' && (
          <Button variant="outline" size="lg" disabled className="w-full tabular-nums">
            <Hourglass aria-hidden />
            {strings.cooldownInput(state.cooldownSeconds)}
          </Button>
        )}
        {isLocked && (
          <Button
            size="lg"
            className="w-full"
            onClick={() => {
              events.handleSubscribeClick()
            }}
          >
            <Lock aria-hidden />
            {strings.lockedInput}
          </Button>
        )}
        {state.inputMode !== 'cooldown' && !isLocked && <ChatInputRow state={state} events={events} />}
        {state.remainingFreeQuestions != null && !isLocked && (
          <p className="flex items-center justify-center gap-1.5 text-[13px] leading-[18px] text-muted-foreground">
            <Zap aria-hidden className="size-3.5" />
            {strings.freeQuestionsLeft(state.remainingFreeQuestions)}
          </p>
        )}
      </div>
    </div>
  )
}
