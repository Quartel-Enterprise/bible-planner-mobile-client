@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.model.route.ChatNavRoute
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.chat.presentation.model.ChatHistoryUiState
import com.quare.bibleplanner.feature.chat.presentation.model.ChatUiAction
import com.quare.bibleplanner.feature.chat.presentation.model.ChatUiEvent
import com.quare.bibleplanner.feature.chat.presentation.viewmodel.ChatViewModel
import org.koin.core.parameter.parametersOf
import org.koin.mp.KoinPlatform

/*
 * Why: the chat's arguments (where it was opened from and the reading it knows about), which ChatPresenter takes back,
 * so TypeScript never builds a route the ViewModel would fail to read.
 */
class JsChatRoute internal constructor(
    internal val route: ChatNavRoute,
)

/*
 * Why: TypeScript can't use the sealed failure, the quota model or the enums, so the chat crosses as plain values.
 * pendingQuestion is the question sent and not yet in the thread (ChatUiState.visiblePendingQuestion); inputMode is
 * "enabled", "cooldown" or "locked"; cooldownSeconds counts down the rate limit's wait; remainingFreeQuestions is null
 * for a Pro user or before the quota loads; activeConversationId is null for a new conversation the server hasn't
 * created yet; failure is "offline" or "rate_limited", null without one or for the free limit, which locks the composer
 * instead.
 */
class JsChatState internal constructor(
    val activeConversationId: String?,
    val contextLabel: String?,
    val messages: Array<JsChatMessage>,
    val pendingQuestion: String?,
    val suggestions: Array<String>,
    val showInitialSuggestions: Boolean,
    val showSuggestionBar: Boolean,
    val isSuggestionBarExpanded: Boolean,
    val input: String,
    val inputMode: String,
    val cooldownSeconds: Int,
    val remainingFreeQuestions: Int?,
    val isThinking: Boolean,
    val isAnswering: Boolean,
    val failure: String?,
    val history: JsChatHistory,
)

// Why: a failed message is drawn as the offline card with a retry, as on the other UIs.
class JsChatMessage internal constructor(
    val id: String,
    val text: String,
    val isFromUser: Boolean,
    val isStreaming: Boolean,
    val isFailed: Boolean,
)

/*
 * Why: expandedActionsId, renamingId and deletingId name the conversation whose actions, rename field or delete
 * confirmation show, null for none.
 */
class JsChatHistory internal constructor(
    val isOpen: Boolean,
    val query: String,
    val groups: Array<JsChatConversationGroup>,
    val hasConversations: Boolean,
    val expandedActionsId: String?,
    val renamingId: String?,
    val renameDraft: String,
    val deletingId: String?,
)

// Why: bucket is "today", "yesterday", "last_7_days" or "month", which has its month (1 to 12) and year.
class JsChatConversationGroup internal constructor(
    val bucket: String,
    val month: Int?,
    val year: Int?,
    val conversations: Array<JsChatConversation>,
)

class JsChatConversation internal constructor(
    val id: String,
    val title: String,
    val preview: String?,
    val relativeTime: JsRelativeTime,
    val isActive: Boolean,
)

/*
 * Why: the shared RelativeTime. kind is "just_now", "minutes_ago" or "hours_ago" (count holds how many), or "date",
 * whose date is worded like the release notes' dates.
 */
class JsRelativeTime internal constructor(
    val kind: String,
    val count: Int?,
    val date: JsRelativeDate?,
)

/*
 * Why: React reaches the ChatViewModel through this presenter (the chat has no SwiftUI screen yet), which
 * maps its state to exported types and clears its ViewModelHolder on dispose(), which saves a draft still waiting for
 * its debounce. The ViewModel navigates through the shared back stack (the paywall, the login warning), which
 * NavigationPresenter draws, and React's back button pops the stack like the Compose entry's.
 */
class ChatPresenter(
    route: JsChatRoute,
) {
    private val holder = ViewModelHolder(ChatViewModel::class) {
        KoinPlatform.getKoin().get { parametersOf(route.route) }
    }

    private var mappedHistory: Pair<ChatHistoryUiState, JsChatHistory>? = null

    fun observeState(onChange: (JsChatState) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state -> onChange(state.toJs(historyOf(state.history))) }
        return JsWatch(watch::cancel)
    }

    // Why: the thread scrolls to its end on this only while it follows the end, as Android's ChatScrollEffect does.
    fun observeScrollToBottom(onScroll: () -> Unit): JsWatch {
        val watch = holder.viewModel.actionWatcher.observe { action ->
            when (action) {
                ChatUiAction.ScrollToBottom -> onScroll()
            }
        }
        return JsWatch(watch::cancel)
    }

    fun handleInputChange(text: String) {
        send(ChatUiEvent.OnInputChanged(text))
    }

    fun handleSendClick() {
        send(ChatUiEvent.OnSendClick)
    }

    fun handleSuggestionClick(suggestion: String) {
        send(ChatUiEvent.OnSuggestionClick(suggestion))
    }

    fun handleSuggestionBarToggle() {
        send(ChatUiEvent.OnSuggestionBarToggle)
    }

    fun handleRetryClick() {
        send(ChatUiEvent.OnRetryClick)
    }

    fun handleSubscribeClick() {
        send(ChatUiEvent.OnSubscribeClick)
    }

    fun handleHistoryClick() {
        send(ChatUiEvent.OnHistoryClick)
    }

    fun handleHistoryDismiss() {
        send(ChatUiEvent.OnHistoryDismiss)
    }

    fun handleHistoryQueryChange(query: String) {
        send(ChatUiEvent.OnHistoryQueryChanged(query))
    }

    fun handleNewConversationClick() {
        send(ChatUiEvent.OnNewConversationClick)
    }

    fun handleConversationClick(conversationId: String) {
        send(ChatUiEvent.OnConversationClick(conversationId))
    }

    fun handleConversationActionsToggle(conversationId: String) {
        send(ChatUiEvent.OnConversationActionsToggle(conversationId))
    }

    fun handleRenameClick(conversationId: String) {
        send(ChatUiEvent.OnRenameConversationClick(conversationId))
    }

    fun handleRenameDraftChange(title: String) {
        send(ChatUiEvent.OnRenameDraftChanged(title))
    }

    fun handleRenameConfirm() {
        send(ChatUiEvent.OnRenameConfirm)
    }

    fun handleRenameCancel() {
        send(ChatUiEvent.OnRenameCancel)
    }

    fun handleDeleteClick(conversationId: String) {
        send(ChatUiEvent.OnDeleteConversationClick(conversationId))
    }

    fun handleDeleteConfirm() {
        send(ChatUiEvent.OnDeleteConfirm)
    }

    fun handleDeleteCancel() {
        send(ChatUiEvent.OnDeleteCancel)
    }

    fun dispose() {
        holder.clear()
    }

    private fun send(event: ChatUiEvent) {
        holder.viewModel.onEvent(event)
    }

    // Why: an answer's every token changes the state; the same history goes out as the same object, so React skips it.
    private fun historyOf(history: ChatHistoryUiState): JsChatHistory {
        mappedHistory?.let { (input, output) -> if (input == history) return output }
        return history.toJs().also { output -> mappedHistory = history to output }
    }
}
