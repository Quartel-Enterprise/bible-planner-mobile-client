import { ArrowUpRight, Clock, Hourglass, LoaderCircle, RefreshCw, WifiOff } from 'lucide-react'

import { Button } from '@/components/ui/button'
import { useMessages } from '@/i18n/I18nProvider'
import { cn } from '@/lib/utils'

/*
 * Why: one message of the thread, the user's on the trailing side on a tint of the primary, the assistant's on the
 * leading side, with a caret while its answer streams. Neither is filled, so the composer's button stays the chat's
 * only accent. The AI writes plain text, so nothing reads as Markdown.
 */
export function ChatBubble({ text, isFromUser, isStreaming }: { text: string; isFromUser: boolean; isStreaming: boolean }) {
  return (
    <div className={cn('flex', isFromUser ? 'justify-end pl-[15%]' : 'justify-start pr-[15%]')}>
      <p
        className={cn(
          'rounded-[18px] px-3.5 py-2.5 text-[15px] leading-6 break-words whitespace-pre-wrap',
          isFromUser ? 'rounded-br-sm bg-primary/15' : 'rounded-tl-sm bg-muted',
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
    <div className="flex justify-start">
      <p role="status" className="flex items-center gap-2 px-1 py-1 text-sm text-muted-foreground">
        <LoaderCircle aria-hidden className="size-4 animate-spin text-primary motion-reduce:animate-none" />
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
      className="flex flex-col items-start gap-2 rounded-xl border bg-card p-4"
    >
      <h2 className="flex items-center gap-2 text-[15px] leading-6 font-bold">
        {isRateLimited ? (
          <Clock aria-hidden className="size-4.5 text-muted-foreground" />
        ) : (
          <WifiOff aria-hidden className="size-4.5 text-muted-foreground" />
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
        <Button variant="outline" size="sm" onClick={onRetry}>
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
      className="flex w-full items-start gap-2.5 rounded-lg border px-3.5 py-2 text-left text-[13px] leading-5 font-medium outline-none hover:bg-accent focus-visible:ring-[3px] focus-visible:ring-ring/50"
    >
      <span className="line-clamp-3 flex-1">{suggestion}</span>
      <ArrowUpRight aria-hidden className="mt-0.5 size-4 shrink-0 text-muted-foreground" />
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
      <h2 aria-hidden className="text-xs font-bold tracking-wide text-muted-foreground">
        {strings.suggestionsLabel}
      </h2>
      {suggestions.map((suggestion) => (
        <ChatSuggestionButton key={suggestion} suggestion={suggestion} onClick={onClick} />
      ))}
    </section>
  )
}
