import { vi } from 'vitest'

import type { ChatConversation, ChatConversationGroup, ChatEvents, ChatHistory, ChatMessage, ChatState } from './model'

/** Builders of the presenter's plain values, so each test states only what it is about. */

export function aMessage(overrides: Partial<ChatMessage> = {}): ChatMessage {
  return { id: 'm1', text: 'Why did Cain kill Abel?', isFromUser: true, isStreaming: false, isFailed: false, ...overrides }
}

export function aConversation(overrides: Partial<ChatConversation> = {}): ChatConversation {
  return {
    id: 'c1',
    title: 'Cain and Abel',
    preview: 'Why did Cain kill Abel?',
    relativeTime: { kind: 'minutes_ago', count: 5, date: null },
    isActive: false,
    ...overrides,
  }
}

export function aGroup(overrides: Partial<ChatConversationGroup> = {}): ChatConversationGroup {
  return { bucket: 'today', month: null, year: null, conversations: [aConversation()], ...overrides }
}

export function aHistory(overrides: Partial<ChatHistory> = {}): ChatHistory {
  return {
    isOpen: false,
    query: '',
    groups: [aGroup()],
    hasConversations: true,
    expandedActionsId: null,
    renamingId: null,
    renameDraft: '',
    deletingId: null,
    ...overrides,
  }
}

export function aState(overrides: Partial<ChatState> = {}): ChatState {
  return {
    activeConversationId: null,
    contextLabel: 'Genesis 4',
    messages: [],
    pendingQuestion: null,
    suggestions: [],
    showInitialSuggestions: false,
    showSuggestionBar: false,
    isSuggestionBarExpanded: false,
    input: '',
    inputMode: 'enabled',
    cooldownSeconds: 0,
    remainingFreeQuestions: null,
    isThinking: false,
    isAnswering: false,
    failure: null,
    history: aHistory(),
    ...overrides,
  }
}

export function fakeEvents() {
  return {
    handleInputChange: vi.fn<(text: string) => void>(),
    handleSendClick: vi.fn<() => void>(),
    handleSuggestionClick: vi.fn<(suggestion: string) => void>(),
    handleSuggestionBarToggle: vi.fn<() => void>(),
    handleRetryClick: vi.fn<() => void>(),
    handleSubscribeClick: vi.fn<() => void>(),
    handleHistoryClick: vi.fn<() => void>(),
    handleHistoryDismiss: vi.fn<() => void>(),
    handleHistoryQueryChange: vi.fn<(query: string) => void>(),
    handleNewConversationClick: vi.fn<() => void>(),
    handleConversationClick: vi.fn<(conversationId: string) => void>(),
    handleConversationActionsToggle: vi.fn<(conversationId: string) => void>(),
    handleRenameClick: vi.fn<(conversationId: string) => void>(),
    handleRenameDraftChange: vi.fn<(title: string) => void>(),
    handleRenameConfirm: vi.fn<() => void>(),
    handleRenameCancel: vi.fn<() => void>(),
    handleDeleteClick: vi.fn<(conversationId: string) => void>(),
    handleDeleteConfirm: vi.fn<() => void>(),
    handleDeleteCancel: vi.fn<() => void>(),
  } satisfies ChatEvents
}
