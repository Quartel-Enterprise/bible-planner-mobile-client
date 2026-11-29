package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.date.RelativeTime
import com.quare.bibleplanner.feature.chat.domain.model.ChatSendFailureModel
import com.quare.bibleplanner.feature.chat.presentation.model.ChatConversationBucket
import com.quare.bibleplanner.feature.chat.presentation.model.ChatConversationGroupUiModel
import com.quare.bibleplanner.feature.chat.presentation.model.ChatConversationUiModel
import com.quare.bibleplanner.feature.chat.presentation.model.ChatHistoryUiState
import com.quare.bibleplanner.feature.chat.presentation.model.ChatMessageUiModel
import com.quare.bibleplanner.feature.chat.presentation.model.ChatUiState
import kotlinx.datetime.number

/*
 * Why: the mapping of ChatPresenter lives in a file that isn't @JsExport, so its helpers stay out of the library's
 * exports (and their names can't clash there).
 */
internal fun ChatUiState.toJs(history: JsChatHistory): JsChatState = JsChatState(
    activeConversationId = activeConversationId,
    contextLabel = contextLabel,
    messages = messages.map { message -> message.toJs() }.toTypedArray(),
    pendingQuestion = visiblePendingQuestion,
    suggestions = suggestions.toTypedArray(),
    showInitialSuggestions = showInitialSuggestions,
    showSuggestionBar = showSuggestionBar,
    isSuggestionBarExpanded = isSuggestionBarExpanded,
    input = input,
    inputMode = inputMode.name.lowercase(),
    cooldownSeconds = cooldownSeconds,
    remainingFreeQuestions = quota?.remainingFree,
    isThinking = isThinking,
    isAnswering = isAnswering,
    failure = failure?.toJsKey(),
    history = history,
)

private fun ChatMessageUiModel.toJs(): JsChatMessage = JsChatMessage(
    id = id,
    text = text,
    isFromUser = isFromUser,
    isStreaming = isStreaming,
    isFailed = isFailed,
)

private fun ChatSendFailureModel.toJsKey(): String? = when (this) {
    ChatSendFailureModel.LimitReached -> null
    is ChatSendFailureModel.RateLimited -> "rate_limited"
    ChatSendFailureModel.Generic, ChatSendFailureModel.ConversationGone -> "offline"
}

internal fun ChatHistoryUiState.toJs(): JsChatHistory = JsChatHistory(
    isOpen = isOpen,
    query = query,
    groups = groups.map { group -> group.toJs() }.toTypedArray(),
    hasConversations = hasConversations,
    expandedActionsId = expandedActionsId,
    renamingId = renamingId,
    renameDraft = renameDraft,
    deletingId = deletingId,
)

private fun ChatConversationGroupUiModel.toJs(): JsChatConversationGroup {
    val inMonth = bucket as? ChatConversationBucket.InMonth
    return JsChatConversationGroup(
        bucket = when (bucket) {
            ChatConversationBucket.Today -> "today"
            ChatConversationBucket.Yesterday -> "yesterday"
            ChatConversationBucket.LastSevenDays -> "last_7_days"
            is ChatConversationBucket.InMonth -> "month"
        },
        month = inMonth?.month?.number,
        year = inMonth?.year,
        conversations = conversations.map { conversation -> conversation.toJs() }.toTypedArray(),
    )
}

private fun ChatConversationUiModel.toJs(): JsChatConversation = JsChatConversation(
    id = id,
    title = title,
    preview = preview,
    relativeTime = relativeTime.toJs(),
    isActive = isActive,
)

private fun RelativeTime.toJs(): JsRelativeTime = when (this) {
    RelativeTime.JustNow -> JsRelativeTime(
        kind = "just_now",
        count = null,
        date = null,
    )

    is RelativeTime.MinutesAgo -> JsRelativeTime(
        kind = "minutes_ago",
        count = minutes,
        date = null,
    )

    is RelativeTime.HoursAgo -> JsRelativeTime(
        kind = "hours_ago",
        count = hours,
        date = null,
    )

    is RelativeTime.OlderThanADay -> JsRelativeTime(
        kind = "date",
        count = null,
        date = representation.toJs(),
    )
}
