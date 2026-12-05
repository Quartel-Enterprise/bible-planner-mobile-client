package com.quare.bibleplanner.android.feature.chat

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quare.bibleplanner.android.designsystem.fold.LocalWindowFold
import com.quare.bibleplanner.android.designsystem.fold.WindowFold
import com.quare.bibleplanner.android.designsystem.fold.WindowFoldOrientation
import com.quare.bibleplanner.android.designsystem.fold.rememberTabletopFold
import com.quare.bibleplanner.android.designsystem.layout.ReserveBottomOverlayHeightEffect
import com.quare.bibleplanner.feature.chat.domain.model.ChatSendFailureModel
import com.quare.bibleplanner.feature.chat.presentation.model.ChatMessageUiModel
import com.quare.bibleplanner.feature.chat.presentation.model.ChatUiEvent
import com.quare.bibleplanner.feature.chat.presentation.model.ChatUiState
import kotlinx.coroutines.flow.Flow

private const val WELCOME_KEY = "welcome"
private const val PENDING_QUESTION_KEY = "pending_question"
private const val THINKING_KEY = "thinking"
private const val FAILURE_KEY = "failure"
private const val SUGGESTIONS_KEY = "suggestions"
private val sidebarLayoutMinWidth = 840.dp
private val foldLayoutMinWidth = 600.dp
private val foldPaneMinWidth = 280.dp
private val headerElevation = 4.dp
private val sparkleSize = 22.dp
private val chatContentMaxWidth = 680.dp

@Composable
internal fun ChatContent(
    uiState: ChatUiState,
    scrollToBottomRequests: Flow<Unit>,
    onEvent: (ChatUiEvent) -> Unit,
    onNavigateBack: () -> Unit,
) {
    val listState = rememberLazyListState()
    var composerHeightPx by remember { mutableFloatStateOf(0f) }
    // Why: standing half open the field sits under the hinge, not at the bottom, so messages keep the bottom edge.
    val isComposerAtBottom = LocalWindowFold.current?.isTabletop != true
    ReserveBottomOverlayHeightEffect { if (isComposerAtBottom) composerHeightPx else 0f }
    ChatScrollEffect(
        requests = scrollToBottomRequests,
        listState = listState,
        hasThread = uiState.messages.isNotEmpty(),
        isAnswering = uiState.isAnswering,
    )
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val tabletopFold = rememberTabletopFold(minWindowWidth = foldLayoutMinWidth)
        // Why: a panel as tall as the window would run across a horizontal hinge, so tabletop keeps the drawer.
        val isWide = maxWidth >= sidebarLayoutMinWidth && tabletopFold == null
        val density = LocalDensity.current
        val layoutDirection = LocalLayoutDirection.current
        /*
         * Why: with a vertical fold the conversations end where the hinge starts and the chat begins where it ends,
         * so nothing to read or tap lies across it. The fold is in left-to-right window pixels. A hinge leaving too
         * little room on either side keeps the default split.
         */
        val foldPaneMinWidthPx = with(density) { foldPaneMinWidth.roundToPx() }
        val sidebarFold = LocalWindowFold.current
            ?.takeIf { isWide && it.orientation == WindowFoldOrientation.VERTICAL }
            ?.let { verticalFold ->
                val startPx = if (layoutDirection == LayoutDirection.Ltr) {
                    verticalFold.bounds.left
                } else {
                    constraints.maxWidth - verticalFold.bounds.right
                }
                val endPx = constraints.maxWidth - startPx - verticalFold.bounds.width
                if (startPx >= foldPaneMinWidthPx && endPx >= foldPaneMinWidthPx) {
                    with(density) { startPx.toDp() to verticalFold.bounds.width.toDp() }
                } else {
                    null
                }
            }
        // Why: a fold only shapes the layout from a 600dp window, so a flip phone keeps the phone layout.
        if (isWide) {
            // Why: the sidebar replaces the drawer, which would otherwise reopen by itself once the window narrows.
            LaunchedEffect(uiState.history.isOpen) {
                if (uiState.history.isOpen) onEvent(ChatUiEvent.OnHistoryDismiss)
            }
            Row(modifier = Modifier.fillMaxSize()) {
                // Why: one call whatever the posture, so the conversations keep their state once the fold is read.
                ChatHistorySidebar(
                    history = uiState.history,
                    onEvent = onEvent,
                    onNavigateBack = onNavigateBack,
                    width = sidebarFold?.first ?: sidebarWidth,
                )
                sidebarFold?.let { (_, hingeWidth) ->
                    Spacer(modifier = Modifier.width(hingeWidth))
                }
                ChatThreadScaffold(
                    uiState = uiState,
                    listState = listState,
                    isWide = true,
                    tabletopFold = tabletopFold,
                    onNavigateBack = onNavigateBack,
                    onEvent = onEvent,
                    onComposerHeightChange = { height -> composerHeightPx = height },
                    modifier = Modifier.weight(1f),
                )
            }
        } else {
            ChatThreadScaffold(
                uiState = uiState,
                listState = listState,
                isWide = false,
                tabletopFold = tabletopFold,
                onNavigateBack = onNavigateBack,
                onEvent = onEvent,
                onComposerHeightChange = { height -> composerHeightPx = height },
                modifier = Modifier.fillMaxSize(),
            )
            ChatHistoryDrawer(
                history = uiState.history,
                onEvent = onEvent,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChatThreadScaffold(
    uiState: ChatUiState,
    listState: LazyListState,
    isWide: Boolean,
    tabletopFold: WindowFold?,
    onNavigateBack: () -> Unit,
    onEvent: (ChatUiEvent) -> Unit,
    onComposerHeightChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    /*
     * Why: standing like a laptop, the conversation is read on the upright half and the suggestions and the field
     * are touched on the half lying flat. With the keyboard open the flat half is the keyboard's, so the field goes
     * back above it.
     */
    val layoutFold = tabletopFold?.takeIf { !WindowInsets.isImeVisible }
    Scaffold(
        modifier = modifier,
        contentWindowInsets = if (isWide) {
            WindowInsets.safeDrawing.only(WindowInsetsSides.End + WindowInsetsSides.Vertical)
        } else {
            ScaffoldDefaults.contentWindowInsets
        },
        topBar = {
            val isScrolled by remember { derivedStateOf { listState.canScrollBackward } }
            val elevation by animateDpAsState(if (isScrolled) headerElevation else 0.dp)
            Surface(shadowElevation = elevation) {
                Column {
                    ChatTopBar(
                        contextLabel = uiState.contextLabel,
                        isWide = isWide,
                        onNavigateBack = onNavigateBack,
                        onEvent = onEvent,
                    )
                    if (!isWide) {
                        ChatContextPill(
                            contextLabel = uiState.contextLabel,
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .padding(
                                    horizontal = 16.dp,
                                    vertical = 6.dp,
                                ).widthIn(max = chatContentMaxWidth),
                        )
                    }
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding(),
        ) {
            /*
             * Why: the list and the composer are called once whatever the posture, so the keyboard opening doesn't
             * rebuild the focused field, which would close the keyboard and bring the tabletop layout back.
             */
            ChatMessageList(
                uiState = uiState,
                listState = listState,
                onEvent = onEvent,
                modifier = if (layoutFold != null) {
                    val listHeight = with(density) { layoutFold.bounds.top.toDp() } - padding.calculateTopPadding()
                    Modifier.height(listHeight.coerceAtLeast(0.dp))
                } else {
                    Modifier.weight(1f)
                },
            )
            if (layoutFold != null) {
                Spacer(modifier = Modifier.height(with(density) { layoutFold.bounds.height.toDp() }))
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (layoutFold != null) Modifier.weight(1f) else Modifier),
                contentAlignment = Alignment.TopCenter,
            ) {
                ChatComposerColumn(
                    uiState = uiState,
                    onEvent = onEvent,
                    onHeightChange = onComposerHeightChange,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatTopBar(
    contextLabel: String?,
    isWide: Boolean,
    onNavigateBack: () -> Unit,
    onEvent: (ChatUiEvent) -> Unit,
) {
    TopAppBar(
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(sparkleSize),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(R.string.chat_title),
                    modifier = Modifier.padding(start = 8.dp),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (isWide && contextLabel != null) {
                    ChatContextChip(
                        contextLabel = contextLabel,
                        modifier = Modifier.padding(start = 10.dp),
                    )
                }
            }
        },
        navigationIcon = {
            if (!isWide) {
                IconButton(onClick = onNavigateBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.chat_back),
                    )
                }
            }
        },
        actions = {
            if (isWide) {
                OutlinedButton(
                    onClick = { onEvent(ChatUiEvent.OnNewConversationClick) },
                    modifier = Modifier.padding(end = 16.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EditNote,
                        contentDescription = null,
                    )
                    Text(
                        text = stringResource(R.string.chat_new),
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
            } else {
                IconButton(onClick = { onEvent(ChatUiEvent.OnNewConversationClick) }) {
                    Icon(
                        imageVector = Icons.Rounded.EditNote,
                        contentDescription = stringResource(R.string.chat_new_conversation),
                    )
                }
                IconButton(onClick = { onEvent(ChatUiEvent.OnHistoryClick) }) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = stringResource(R.string.chat_conversations),
                    )
                }
            }
        },
    )
}

@Composable
private fun ChatMessageList(
    uiState: ChatUiState,
    listState: LazyListState,
    onEvent: (ChatUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val welcomeText = uiState.contextLabel
        ?.let { stringResource(R.string.chat_welcome_with_context, it) }
        ?: stringResource(R.string.chat_welcome_generic)
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        state = listState,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item(key = WELCOME_KEY) {
            ChatMessageBubble(
                message = ChatMessageUiModel(
                    id = WELCOME_KEY,
                    text = welcomeText,
                    isFromUser = false,
                    isStreaming = false,
                    isFailed = false,
                ),
                modifier = Modifier.centeredContent(),
            )
        }
        items(
            items = uiState.messages,
            key = { message -> message.id },
        ) { message ->
            if (message.isFailed) {
                ChatFailureCard(
                    failure = ChatSendFailureModel.Generic,
                    cooldownSeconds = uiState.cooldownSeconds,
                    onRetryClick = { onEvent(ChatUiEvent.OnRetryClick) },
                    modifier = Modifier.centeredContent(),
                )
            } else {
                ChatMessageBubble(
                    message = message,
                    modifier = Modifier.centeredContent(),
                )
            }
        }
        uiState.visiblePendingQuestion?.let { question ->
            item(key = PENDING_QUESTION_KEY) {
                ChatMessageBubble(
                    message = ChatMessageUiModel(
                        id = PENDING_QUESTION_KEY,
                        text = question,
                        isFromUser = true,
                        isStreaming = false,
                        isFailed = false,
                    ),
                    modifier = Modifier.centeredContent(),
                )
            }
        }
        if (uiState.isThinking) {
            item(key = THINKING_KEY) {
                ChatThinkingIndicator(modifier = Modifier.centeredContent())
            }
        }
        uiState.failure?.let { failure ->
            item(key = FAILURE_KEY) {
                ChatFailureCard(
                    failure = failure,
                    cooldownSeconds = uiState.cooldownSeconds,
                    onRetryClick = { onEvent(ChatUiEvent.OnRetryClick) },
                    modifier = Modifier.centeredContent(),
                )
            }
        }
        if (uiState.showInitialSuggestions) {
            item(key = SUGGESTIONS_KEY) {
                ChatSuggestionChipColumn(
                    suggestions = uiState.suggestions,
                    onSuggestionClick = { suggestion -> onEvent(ChatUiEvent.OnSuggestionClick(suggestion)) },
                    modifier = Modifier.centeredContent(),
                )
            }
        }
    }
}

@Composable
private fun ChatComposerColumn(
    uiState: ChatUiState,
    onEvent: (ChatUiEvent) -> Unit,
    onHeightChange: (Float) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .onSizeChanged { size -> onHeightChange(size.height.toFloat()) }
            .padding(
                horizontal = 16.dp,
                vertical = 8.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (uiState.showSuggestionBar) {
            ChatSuggestionBar(
                suggestions = uiState.suggestions,
                isExpanded = uiState.isSuggestionBarExpanded,
                onToggle = { onEvent(ChatUiEvent.OnSuggestionBarToggle) },
                onSuggestionClick = { suggestion -> onEvent(ChatUiEvent.OnSuggestionClick(suggestion)) },
                modifier = Modifier.widthIn(max = chatContentMaxWidth),
            )
        }
        ChatInputBar(
            input = uiState.input,
            mode = uiState.inputMode,
            cooldownSeconds = uiState.cooldownSeconds,
            contextLabel = uiState.contextLabel,
            quota = uiState.quota,
            onInputChange = { text -> onEvent(ChatUiEvent.OnInputChanged(text)) },
            onSendClick = { onEvent(ChatUiEvent.OnSendClick) },
            onSubscribeClick = { onEvent(ChatUiEvent.OnSubscribeClick) },
            modifier = Modifier.widthIn(max = chatContentMaxWidth),
        )
        Spacer(modifier = Modifier.height(4.dp))
    }
}

private fun Modifier.centeredContent(): Modifier = this
    .widthIn(max = chatContentMaxWidth)
    .fillMaxWidth()
