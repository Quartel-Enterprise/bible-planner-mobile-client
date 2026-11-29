/*
 * The shapes of the shared library's chat types that the screen reads (JsChatState and the rest of ChatPresenter.kt),
 * so the components take plain objects in tests and the real classes in the app.
 */
import type { RelativeDate } from '@/lib/relativeDate'

export interface ChatMessage {
  readonly id: string
  readonly text: string
  readonly isFromUser: boolean
  readonly isStreaming: boolean
  /** Drawn as the offline card with a retry. */
  readonly isFailed: boolean
}

/** "just_now", "minutes_ago" or "hours_ago" (count holds how many), or "older", worded by date. */
export interface RelativeTime {
  readonly kind: string
  readonly count: number | null | undefined
  readonly date: RelativeDate | null | undefined
}

export interface ChatConversation {
  readonly id: string
  readonly title: string
  readonly preview: string | null | undefined
  readonly relativeTime: RelativeTime
  readonly isActive: boolean
}

export interface ChatConversationGroup {
  /** "today", "yesterday", "last_7_days" or "month". */
  readonly bucket: string
  /** 1 to 12, for a month group. */
  readonly month: number | null | undefined
  readonly year: number | null | undefined
  readonly conversations: readonly ChatConversation[]
}

export interface ChatHistory {
  /** Whether the narrow layout's history sheet shows; the wide layout always shows the history. */
  readonly isOpen: boolean
  readonly query: string
  readonly groups: readonly ChatConversationGroup[]
  readonly hasConversations: boolean
  readonly expandedActionsId: string | null | undefined
  readonly renamingId: string | null | undefined
  readonly renameDraft: string
  readonly deletingId: string | null | undefined
}

export interface ChatState {
  /** null for a new conversation the server hasn't created yet. */
  readonly activeConversationId: string | null | undefined
  readonly contextLabel: string | null | undefined
  readonly messages: readonly ChatMessage[]
  /** The question sent and not in the thread yet. */
  readonly pendingQuestion: string | null | undefined
  readonly suggestions: readonly string[]
  readonly showInitialSuggestions: boolean
  readonly showSuggestionBar: boolean
  readonly isSuggestionBarExpanded: boolean
  readonly input: string
  /** "enabled", "cooldown" or "locked". */
  readonly inputMode: string
  readonly cooldownSeconds: number
  /** null for a Pro user or before the quota loads. */
  readonly remainingFreeQuestions: number | null | undefined
  readonly isThinking: boolean
  readonly isAnswering: boolean
  /** "offline" or "rate_limited", null without one. */
  readonly failure: string | null | undefined
  readonly history: ChatHistory
}

/** The history's events: ChatPresenter's handle methods, or a test's fake. */
export interface ChatHistoryEvents {
  handleHistoryDismiss(): void
  handleHistoryQueryChange(query: string): void
  handleNewConversationClick(): void
  handleConversationClick(conversationId: string): void
  handleConversationActionsToggle(conversationId: string): void
  handleRenameClick(conversationId: string): void
  handleRenameDraftChange(title: string): void
  handleRenameConfirm(): void
  handleRenameCancel(): void
  handleDeleteClick(conversationId: string): void
  handleDeleteConfirm(): void
  handleDeleteCancel(): void
}

/** Every event the screen sends. */
export interface ChatEvents extends ChatHistoryEvents {
  handleInputChange(text: string): void
  handleSendClick(): void
  handleSuggestionClick(suggestion: string): void
  handleSuggestionBarToggle(): void
  handleRetryClick(): void
  handleSubscribeClick(): void
  handleHistoryClick(): void
}
