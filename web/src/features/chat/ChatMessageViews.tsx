import { ArrowUpRight, Clock, Hourglass, LoaderCircle, RefreshCw, WifiOff } from 'lucide-react'

import { Button } from '@/components/ui/button'
import { useMessages } from '@/i18n/I18nProvider'
import { cn } from '@/lib/utils'

/*
 * Why: one message of the thread, the user's on the trailing side in the primary color, the assistant's on the leading
 * side, with a caret while its answer streams. The AI writes plain text, so nothing reads as Markdown.
 */
export function ChatBubble({ text, isFromUser, isStreaming }: { text: string; isFromUser: boolean; isStreaming: boolean }) {
  return (
    <div className={cn('flex', isFromUser ? 'justify-end pl-10' : 'justify-start pr-10')}>
      <p
        className={cn(
          'rounded-2xl px-3.5 py-2.5 break-words whitespace-pre-wrap',
          isFromUser ? 'bg-primary text-primary-foreground' : 'bg-muted text-foreground',
        )}
      >
        {text}
        {isStreaming && (
          <span aria-hidden data-testid="streaming-caret" className="text-primary">
            {' ▌'}
          </span>
        )}
      </p>
    </div>
  )
}

/** Shown while the assistant works on an answer that hasn't started streaming. */
export function ChatThinkingRow() {
  const strings = useMessages().chat
  return (
    <div className="flex justify-start pr-10">
      <p role="status" className="flex items-center gap-2 rounded-2xl bg-muted px-3.5 py-2.5 text-muted-foreground">
        <LoaderCircle aria-hidden className="size-4 animate-spin" />
        {strings.thinking}
      </p>
    </div>
  )
}

interface FailureProps {
  /** "offline" or "rate_limited". */
  kind: string
  cooldownSeconds: number
  onRetry: () => void
}

/** A send that failed: offline with a retry, or rate limited with the seconds left before the retry comes back. */
export function ChatFailureCard({ kind, cooldownSeconds, onRetry }: FailureProps) {
  const strings = useMessages().chat
  const isRateLimited = kind === 'rate_limited'
  return (
    <section
      aria-label={isRateLimited ? strings.rateLimitTitle : strings.offlineTitle}
      className="mr-6 flex flex-col items-start gap-2 rounded-2xl bg-muted p-3.5"
    >
      <h2 className="flex items-center gap-2 text-sm font-semibold">
        {isRateLimited ? (
          <Clock aria-hidden className="size-4 text-primary" />
        ) : (
          <WifiOff aria-hidden className="size-4 text-destructive" />
        )}
        {isRateLimited ? strings.rateLimitTitle : strings.offlineTitle}
      </h2>
      <p className="text-sm text-muted-foreground">{isRateLimited ? strings.rateLimitMessage : strings.offlineMessage}</p>
      {isRateLimited && cooldownSeconds > 0 ? (
        <p className="flex items-center gap-1.5 text-sm text-muted-foreground tabular-nums">
          <Hourglass aria-hidden className="size-4" />
          {strings.rateLimitCountdown(cooldownSeconds)}
        </p>
      ) : (
        <Button size="sm" onClick={onRetry}>
          <RefreshCw aria-hidden />
          {strings.retry}
        </Button>
      )}
    </section>
  )
}

/** A suggested question, in the thread before the first message or in the composer's suggestion bar after it. */
export function ChatSuggestionButton({ suggestion, onClick }: { suggestion: string; onClick: (suggestion: string) => void }) {
  return (
    <button
      type="button"
      onClick={() => {
        onClick(suggestion)
      }}
      className="flex w-full items-start gap-2.5 rounded-xl bg-accent/60 px-3 py-2.5 text-left text-sm outline-none hover:bg-accent focus-visible:ring-[3px] focus-visible:ring-ring/50"
    >
      <span className="line-clamp-3 flex-1">{suggestion}</span>
      <ArrowUpRight aria-hidden className="size-4 shrink-0 text-primary" />
    </button>
  )
}

/** The questions offered before the first message, each sent on a click. */
export function ChatSuggestionList({
  suggestions,
  onClick,
}: {
  suggestions: readonly string[]
  onClick: (suggestion: string) => void
}) {
  const strings = useMessages().chat
  return (
    <section aria-label={strings.suggestionsLabel} className="flex flex-col gap-2">
      <h2 aria-hidden className="text-xs font-semibold text-muted-foreground">
        {strings.suggestionsLabel}
      </h2>
      {suggestions.map((suggestion) => (
        <ChatSuggestionButton key={suggestion} suggestion={suggestion} onClick={onClick} />
      ))}
    </section>
  )
}
