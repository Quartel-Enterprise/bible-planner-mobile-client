package com.quare.bibleplanner.feature.chat.presentation.viewmodel

import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.loginwarning.LoginWarningReason
import com.quare.bibleplanner.core.model.route.ChatEntrySource
import com.quare.bibleplanner.core.model.route.ChatNavRoute
import com.quare.bibleplanner.core.model.route.LoginWarningNavRoute
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import com.quare.bibleplanner.feature.chat.domain.coordinator.FakeChatStreamCoordinator
import com.quare.bibleplanner.feature.chat.domain.coordinator.FakeChatSyncCoordinator
import com.quare.bibleplanner.feature.chat.domain.model.ChatContextModel
import com.quare.bibleplanner.feature.chat.domain.model.ChatConversationModel
import com.quare.bibleplanner.feature.chat.domain.model.ChatMessageModel
import com.quare.bibleplanner.feature.chat.domain.model.ChatPlanDayModel
import com.quare.bibleplanner.feature.chat.domain.model.ChatQuotaModel
import com.quare.bibleplanner.feature.chat.domain.model.ChatRoleModel
import com.quare.bibleplanner.feature.chat.domain.model.ChatSendFailureModel
import com.quare.bibleplanner.feature.chat.domain.repository.FakeChatRepository
import com.quare.bibleplanner.feature.chat.domain.usecase.ChatUseCases
import com.quare.bibleplanner.feature.chat.domain.usecase.DeleteChatConversationUseCase
import com.quare.bibleplanner.feature.chat.domain.usecase.LoadChatMessagesUseCase
import com.quare.bibleplanner.feature.chat.domain.usecase.ObserveChatConversationsUseCase
import com.quare.bibleplanner.feature.chat.domain.usecase.ObserveChatDraftUseCase
import com.quare.bibleplanner.feature.chat.domain.usecase.ObserveChatMessagesUseCase
import com.quare.bibleplanner.feature.chat.domain.usecase.ObserveChatQuotaUseCase
import com.quare.bibleplanner.feature.chat.domain.usecase.RefreshChatConversationsUseCase
import com.quare.bibleplanner.feature.chat.domain.usecase.RefreshChatQuotaUseCase
import com.quare.bibleplanner.feature.chat.domain.usecase.RenameChatConversationUseCase
import com.quare.bibleplanner.feature.chat.domain.usecase.SaveChatDraftUseCase
import com.quare.bibleplanner.feature.chat.domain.usecase.SyncChatRemoteChangesUseCase
import com.quare.bibleplanner.feature.chat.presentation.answer.ChatAnswerWait
import com.quare.bibleplanner.feature.chat.presentation.draft.ChatDraftAutosave
import com.quare.bibleplanner.feature.chat.presentation.mapper.ChatConversationGroupMapper
import com.quare.bibleplanner.feature.chat.presentation.mapper.ChatMessageUiMapper
import com.quare.bibleplanner.feature.chat.presentation.model.ChatInputMode
import com.quare.bibleplanner.feature.chat.presentation.model.ChatUiAction
import com.quare.bibleplanner.feature.chat.presentation.model.ChatUiEvent
import com.quare.bibleplanner.feature.chat.presentation.model.ChatUiState
import com.quare.bibleplanner.ui.testing.viewmodel.ViewModelTestStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
internal class ChatViewModelTest {
    private val readingPlanDay = ChatPlanDayModel(
        dayNumber = 4,
        weekNumber = 1,
        readingPlanType = "CHRONOLOGICAL",
    )
    private val testDispatcher = UnconfinedTestDispatcher()
    private val viewModelStore = ViewModelTestStore(testDispatcher)
    private val repository = FakeChatRepository()
    private val coordinator = FakeChatStreamCoordinator()
    private val trackedEvents = mutableListOf<Pair<String, Map<String, Any>>>()
    private val navigator = Navigator()
    private val authenticatedUserId = MutableStateFlow<String?>("user-1")
    private var chatContext: ChatContextModel? = null
    private var chatSuggestions: List<String> = emptyList()
    private var defaultSuggestions: List<String> = emptyList()
    private var entrySource: ChatEntrySource = ChatEntrySource.DAY_STUDY_QUESTIONS
    private var chapterBookId: String? = null
    private var chapterNumber: Int? = null
    private val requestedContextRoutes = mutableListOf<ChatNavRoute>()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN typed text WHEN sending THEN the request reaches the coordinator and the input clears`() =
        runTest(testDispatcher) {
            // Given
            val viewModel = createViewModel()
            viewModel.onEvent(ChatUiEvent.OnInputChanged("Por que Caim matou Abel?"))

            // When
            viewModel.onEvent(ChatUiEvent.OnSendClick)

            // Then
            assertEquals("Por que Caim matou Abel?", coordinator.startedRequests.single().message)
            assertNull(coordinator.startedRequests.single().conversationId)
            assertEquals("", viewModel.uiState.value.input)
            assertTrue(trackedEvents.any { it.first == AnalyticsEventNames.AI_CHAT_MESSAGE_SENT })
        }

    @Test
    fun `GIVEN a signed-out reader WHEN sending THEN login is asked`() = runTest(testDispatcher) {
        // Given
        authenticatedUserId.value = null
        val viewModel = createViewModel()
        val commands = mutableListOf<NavigationCommand>()
        val collection = launch { navigator.commands.collect(commands::add) }
        viewModel.onEvent(ChatUiEvent.OnInputChanged("Por que Caim matou Abel?"))

        // When
        viewModel.onEvent(ChatUiEvent.OnSendClick)

        // Then
        assertTrue(coordinator.startedRequests.isEmpty())
        assertEquals(
            listOf<NavigationCommand>(
                NavigationCommand.Navigate(LoginWarningNavRoute(LoginWarningReason.AiChat.key)),
            ),
            commands,
        )
        assertTrue(trackedEvents.none { it.first == AnalyticsEventNames.AI_CHAT_MESSAGE_SENT })
        collection.cancel()
    }

    @Test
    fun `GIVEN a signed-out reader WHEN they sign in THEN the history and quota load`() = runTest(testDispatcher) {
        // Given
        authenticatedUserId.value = null
        createViewModel()
        assertTrue(repository.refreshedConversations == 0)

        // When
        authenticatedUserId.value = "user-1"

        // Then
        assertTrue(repository.refreshedConversations > 0)
        assertTrue(repository.refreshedQuota > 0)
    }

    @Test
    fun `GIVEN the study has no questions WHEN opening the chat THEN the starters stand in`() =
        runTest(testDispatcher) {
            // Given
            entrySource = ChatEntrySource.DAY_STUDY_QUESTIONS
            chatContext = readingContext()
            chatSuggestions = emptyList()
            defaultSuggestions = listOf(STARTER)

            // When
            val viewModel = createViewModel()

            // Then
            assertEquals(listOf(STARTER), viewModel.uiState.value.suggestions)
        }

    @Test
    fun `GIVEN study questions WHEN opening the chat from the study THEN its questions lead the starters`() =
        runTest(testDispatcher) {
            // Given
            entrySource = ChatEntrySource.DAY_STUDY_QUESTIONS
            chatContext = readingContext()
            chatSuggestions = listOf(SUGGESTION)
            defaultSuggestions = listOf(STARTER)

            // When
            val viewModel = createViewModel()

            // Then
            assertEquals(listOf(SUGGESTION, STARTER), viewModel.uiState.value.suggestions)
        }

    @Test
    fun `GIVEN a study question repeats a starter WHEN opening the chat THEN it is offered once`() =
        runTest(testDispatcher) {
            // Given
            entrySource = ChatEntrySource.DAY_STUDY_QUESTIONS
            chatContext = readingContext()
            chatSuggestions = listOf(SUGGESTION)
            defaultSuggestions = listOf(SUGGESTION, STARTER)

            // When
            val viewModel = createViewModel()

            // Then
            assertEquals(listOf(SUGGESTION, STARTER), viewModel.uiState.value.suggestions)
        }

    @Test
    fun `GIVEN the study is generated WHEN opening from the day THEN its questions lead the starters`() =
        runTest(testDispatcher) {
            // Given
            entrySource = ChatEntrySource.DAY_FAB
            chatContext = readingContext()
            chatSuggestions = listOf(SUGGESTION)
            defaultSuggestions = listOf(STARTER)

            // When
            val viewModel = createViewModel()

            // Then
            assertEquals(listOf(SUGGESTION, STARTER), viewModel.uiState.value.suggestions)
        }

    @Test
    fun `GIVEN no study is generated WHEN opening from the day THEN the starters stand alone`() =
        runTest(testDispatcher) {
            // Given
            entrySource = ChatEntrySource.DAY_FAB
            chatContext = readingContext()
            chatSuggestions = emptyList()
            defaultSuggestions = listOf(STARTER)

            // When
            val viewModel = createViewModel()

            // Then
            assertEquals(listOf(STARTER), viewModel.uiState.value.suggestions)
        }

    @Test
    fun `GIVEN the day already has a conversation WHEN opening the chat THEN it is resumed`() =
        runTest(testDispatcher) {
            // Given
            chatContext = readingContext()
            repository.conversations.value = listOf(conversation(planDay = readingPlanDay))

            // When
            val viewModel = createViewModel()

            // Then
            assertEquals(listOf("day-conversation"), repository.loadedConversationIds)
            assertEquals("Gênesis 4-7", viewModel.uiState.value.contextLabel)
        }

    @Test
    fun `GIVEN a conversation of another day WHEN opening the chat THEN a new one is started`() =
        runTest(testDispatcher) {
            // Given
            chatContext = readingContext()
            repository.conversations.value = listOf(conversation(planDay = readingPlanDay.copy(dayNumber = 5)))

            // When
            createViewModel()

            // Then
            assertTrue(repository.loadedConversationIds.isEmpty())
        }

    @Test
    fun `GIVEN the day has a conversation WHEN starting a new one THEN it is left behind`() = runTest(testDispatcher) {
        // Given
        chatContext = readingContext()
        defaultSuggestions = listOf(STARTER)
        repository.conversations.value = listOf(conversation(planDay = readingPlanDay))
        val viewModel = createViewModel()

        // When
        viewModel.onEvent(ChatUiEvent.OnNewConversationClick)

        // Then
        assertNull(viewModel.uiState.value.contextLabel)
        assertEquals(listOf(STARTER), viewModel.uiState.value.suggestions)
        assertNull(viewModel.uiState.value.activeConversationId)
    }

    @Test
    fun `GIVEN a new conversation was started WHEN the day thread syncs THEN it does not take over`() =
        runTest(testDispatcher) {
            // Given
            chatContext = readingContext()
            val viewModel = createViewModel()
            viewModel.onEvent(ChatUiEvent.OnNewConversationClick)

            // When
            repository.conversations.value = listOf(conversation(planDay = readingPlanDay))

            // Then
            assertTrue(repository.loadedConversationIds.isEmpty())
            assertNull(viewModel.uiState.value.contextLabel)
        }

    @Test
    fun `GIVEN a question with no answer yet WHEN watching from another device THEN it thinks`() =
        runTest(testDispatcher) {
            // Given
            repository.conversations.value = listOf(conversation(planDay = null))
            repository.messages.value = mapOf(
                "day-conversation" to listOf(
                    ChatMessageModel(
                        id = "question-1",
                        role = ChatRoleModel.USER,
                        content = SUGGESTION,
                        isStreaming = false,
                        isFailed = false,
                        createdAt = Clock.System.now(),
                    ),
                ),
            )
            val viewModel = createViewModel()

            // When
            viewModel.onEvent(ChatUiEvent.OnConversationClick("day-conversation"))

            // Then
            assertTrue(viewModel.uiState.value.isThinking)
        }

    @Test
    fun `GIVEN an answered question WHEN watching from another device THEN it does not think`() =
        runTest(testDispatcher) {
            // Given
            repository.conversations.value = listOf(conversation(planDay = null))
            repository.messages.value = mapOf(
                "day-conversation" to listOf(
                    ChatMessageModel(
                        id = "question-1",
                        role = ChatRoleModel.USER,
                        content = SUGGESTION,
                        isStreaming = false,
                        isFailed = false,
                        createdAt = Clock.System.now(),
                    ),
                    ChatMessageModel(
                        id = "answer-1",
                        role = ChatRoleModel.ASSISTANT,
                        content = "Por inveja.",
                        isStreaming = false,
                        isFailed = false,
                        createdAt = Clock.System.now(),
                    ),
                ),
            )
            val viewModel = createViewModel()

            // When
            viewModel.onEvent(ChatUiEvent.OnConversationClick("day-conversation"))

            // Then
            assertTrue(!viewModel.uiState.value.isThinking)
        }

    @Test
    fun `GIVEN a saved draft WHEN opening the chat THEN the composer is filled`() = runTest(testDispatcher) {
        // Given
        chatContext = readingContext()
        repository.drafts.value = mapOf(DAY_DRAFT_KEY to "Por que")

        // When
        val viewModel = createViewModel()

        // Then
        assertEquals("Por que", viewModel.uiState.value.input)
    }

    @Test
    fun `GIVEN typing in the day thread WHEN switching threads before the save THEN it lands in the day slot`() =
        runTest(testDispatcher) {
            // Given
            chatContext = readingContext()
            val viewModel = createViewModel()
            viewModel.onEvent(ChatUiEvent.OnInputChanged("Por que Caim"))

            // When
            viewModel.onEvent(ChatUiEvent.OnNewConversationClick)
            advanceUntilIdle()

            // Then
            assertEquals("Por que Caim", repository.drafts.value[DAY_DRAFT_KEY])
            assertNull(repository.drafts.value["new"])
        }

    @Test
    fun `GIVEN a hydrated composer WHEN the draft is cleared elsewhere THEN the composer clears`() =
        runTest(testDispatcher) {
            // Given
            chatContext = readingContext()
            repository.drafts.value = mapOf(DAY_DRAFT_KEY to "teste")
            val viewModel = createViewModel()
            assertEquals("teste", viewModel.uiState.value.input)

            // When
            repository.drafts.value = mapOf(DAY_DRAFT_KEY to "")

            // Then
            assertEquals("", viewModel.uiState.value.input)
        }

    @Test
    fun `GIVEN local typing WHEN the draft is cleared elsewhere THEN the typing is kept`() = runTest(testDispatcher) {
        // Given
        chatContext = readingContext()
        repository.drafts.value = mapOf(DAY_DRAFT_KEY to "teste")
        val viewModel = createViewModel()
        viewModel.onEvent(ChatUiEvent.OnInputChanged("minha pergunta"))

        // When
        repository.drafts.value = mapOf(DAY_DRAFT_KEY to "")

        // Then
        assertEquals("minha pergunta", viewModel.uiState.value.input)
    }

    @Test
    fun `GIVEN typed text WHEN the debounce elapses THEN the draft is saved`() = runTest(testDispatcher) {
        // Given
        chatContext = readingContext()
        val viewModel = createViewModel()
        viewModel.onEvent(ChatUiEvent.OnInputChanged("Por que Caim"))

        // When
        advanceUntilIdle()

        // Then
        assertEquals("Por que Caim", repository.drafts.value[DAY_DRAFT_KEY])
    }

    @Test
    fun `GIVEN text typed within the debounce WHEN the chat closes THEN the draft is saved`() = viewModelStore.runTest {
        // Given
        chatContext = readingContext()
        val viewModel = viewModelStore.create(ChatViewModel::class) { createViewModel() }
        viewModel.onEvent(ChatUiEvent.OnInputChanged("Por que Caim"))

        // When
        viewModelStore.clear()

        // Then
        assertEquals("Por que Caim", repository.drafts.value[DAY_DRAFT_KEY])
    }

    @Test
    fun `GIVEN a saved draft just sent WHEN the chat closes during the clearing write THEN the draft is cleared`() =
        viewModelStore.runTest {
            // Given
            chatContext = readingContext()
            repository.drafts.value = mapOf(DAY_DRAFT_KEY to "Por que Caim")
            repository.draftWriteDelay = 1.seconds
            val viewModel = viewModelStore.create(ChatViewModel::class) { createViewModel() }
            viewModel.onEvent(ChatUiEvent.OnSendClick)

            // When
            viewModelStore.clear()
            advanceUntilIdle()

            // Then
            assertEquals("", repository.drafts.value[DAY_DRAFT_KEY])
        }

    @Test
    fun `GIVEN a draft WHEN the question is sent THEN the draft is cleared`() = runTest(testDispatcher) {
        // Given
        chatContext = readingContext()
        val viewModel = createViewModel()
        viewModel.onEvent(ChatUiEvent.OnInputChanged("Por que Caim matou Abel?"))

        // When
        viewModel.onEvent(ChatUiEvent.OnSendClick)
        advanceUntilIdle()

        // Then
        assertEquals("", repository.drafts.value[DAY_DRAFT_KEY])
    }

    @Test
    fun `GIVEN the suggestion bar is open WHEN sending THEN it closes`() = runTest(testDispatcher) {
        // Given
        val viewModel = createViewModel()
        viewModel.onEvent(ChatUiEvent.OnSuggestionBarToggle)
        assertTrue(viewModel.uiState.value.isSuggestionBarExpanded)
        viewModel.onEvent(ChatUiEvent.OnInputChanged("Por que Caim matou Abel?"))

        // When
        viewModel.onEvent(ChatUiEvent.OnSendClick)

        // Then
        assertTrue(!viewModel.uiState.value.isSuggestionBarExpanded)
    }

    @Test
    fun `GIVEN the suggestion bar is open WHEN tapping a chip THEN it closes`() = runTest(testDispatcher) {
        // Given
        val viewModel = createViewModelWithSuggestion()
        viewModel.onEvent(ChatUiEvent.OnSuggestionBarToggle)

        // When
        viewModel.onEvent(ChatUiEvent.OnSuggestionClick(SUGGESTION))

        // Then
        assertTrue(!viewModel.uiState.value.isSuggestionBarExpanded)
        assertEquals(SUGGESTION, coordinator.startedRequests.single().message)
    }

    @Test
    fun `GIVEN a new conversation WHEN sending THEN the suggestions leave before the answer`() =
        runTest(testDispatcher) {
            // Given
            val viewModel = createViewModelWithSuggestion()
            advanceUntilIdle()
            assertTrue(viewModel.uiState.value.showInitialSuggestions)
            viewModel.onEvent(ChatUiEvent.OnInputChanged("Por que Abel foi morto?"))

            // When
            viewModel.onEvent(ChatUiEvent.OnSendClick)

            // Then
            val state = viewModel.uiState.value
            assertTrue(state.messages.isEmpty())
            assertTrue(!state.showInitialSuggestions)
        }

    @Test
    fun `GIVEN a typed question WHEN sending it THEN the thread is scrolled to the bottom`() = runTest(testDispatcher) {
        // Given
        val viewModel = createViewModel()
        val actions = mutableListOf<ChatUiAction>()
        val collection = launch { viewModel.uiAction.collect(actions::add) }
        viewModel.onEvent(ChatUiEvent.OnInputChanged("Por que Caim matou Abel?"))

        // When
        viewModel.onEvent(ChatUiEvent.OnSendClick)

        // Then
        assertTrue(actions.contains(ChatUiAction.ScrollToBottom))
        collection.cancel()
    }

    @Test
    fun `GIVEN a native UI watches the state WHEN typing THEN receives the typed input`() = runTest(testDispatcher) {
        // Given
        val viewModel = createViewModel()
        val states = mutableListOf<ChatUiState>()
        viewModel.stateWatcher.observe { states += it }

        // When
        viewModel.onEvent(ChatUiEvent.OnInputChanged("Por que Caim matou Abel?"))

        // Then
        assertEquals(
            expected = "Por que Caim matou Abel?",
            actual = states.last().input,
        )
        assertEquals(
            expected = viewModel.uiState.value,
            actual = states.last(),
        )
    }

    @Test
    fun `GIVEN a native UI watches the actions WHEN sending a question THEN receives the scroll to the bottom`() =
        runTest(testDispatcher) {
            // Given
            val viewModel = createViewModel()
            val watchedActions = mutableListOf<ChatUiAction>()
            viewModel.actionWatcher.observe { watchedActions += it }
            viewModel.onEvent(ChatUiEvent.OnInputChanged("Por que Caim matou Abel?"))

            // When
            viewModel.onEvent(ChatUiEvent.OnSendClick)

            // Then
            assertTrue(watchedActions.contains(ChatUiAction.ScrollToBottom))
        }

    @Test
    fun `GIVEN an open thread WHEN a streamed answer appears and its tokens arrive THEN it scrolls once`() =
        runTest(testDispatcher) {
            // Given
            repository.conversations.value = listOf(conversation(planDay = null))
            repository.messages.value = mapOf(CONVERSATION_ID to listOf(question()))
            val viewModel = createViewModel()
            viewModel.onEvent(ChatUiEvent.OnConversationClick(CONVERSATION_ID))
            val actions = mutableListOf<ChatUiAction>()
            backgroundScope.launch { viewModel.uiAction.collect(actions::add) }

            // When
            streamAnswer(
                listOf(
                    "Caim",
                    "Caim matou",
                    "Caim matou Abel",
                    "Caim matou Abel por inveja.",
                ),
            )

            // Then
            assertEquals(
                expected = listOf<ChatUiAction>(ChatUiAction.ScrollToBottom),
                actual = actions,
            )
        }

    @Test
    fun `GIVEN a streamed answer WHEN it finishes THEN it scrolls once more and never per token`() =
        runTest(testDispatcher) {
            // Given
            repository.conversations.value = listOf(conversation(planDay = null))
            repository.messages.value = mapOf(CONVERSATION_ID to listOf(question()))
            val viewModel = createViewModel()
            viewModel.onEvent(ChatUiEvent.OnConversationClick(CONVERSATION_ID))
            val actions = mutableListOf<ChatUiAction>()
            backgroundScope.launch { viewModel.uiAction.collect(actions::add) }
            streamAnswer(
                listOf(
                    "Caim",
                    "Caim matou",
                    "Caim matou Abel por inveja.",
                ),
            )

            // When
            repository.messages.value = mapOf(
                CONVERSATION_ID to listOf(
                    question(),
                    answer(
                        content = "Caim matou Abel por inveja.",
                        isStreaming = false,
                    ),
                ),
            )

            // Then
            assertEquals(
                expected = listOf<ChatUiAction>(
                    ChatUiAction.ScrollToBottom,
                    ChatUiAction.ScrollToBottom,
                ),
                actual = actions,
            )
        }

    @Test
    fun `GIVEN a signed-out reader WHEN tapping a suggestion THEN the chip is kept`() = runTest(testDispatcher) {
        // Given
        authenticatedUserId.value = null
        val viewModel = createViewModelWithSuggestion()

        // When
        viewModel.onEvent(ChatUiEvent.OnSuggestionClick(SUGGESTION))

        // Then
        assertTrue(coordinator.startedRequests.isEmpty())
        assertEquals(listOf(SUGGESTION), viewModel.uiState.value.suggestions)
    }

    @Test
    fun `GIVEN a signed-in reader WHEN tapping a suggestion THEN it is sent and spent`() = runTest(testDispatcher) {
        // Given
        val viewModel = createViewModelWithSuggestion()

        // When
        viewModel.onEvent(ChatUiEvent.OnSuggestionClick(SUGGESTION))

        // Then
        assertEquals(SUGGESTION, coordinator.startedRequests.single().message)
        assertTrue(
            viewModel.uiState.value.suggestions
                .isEmpty(),
        )
    }

    @Test
    fun `GIVEN blank text WHEN sending THEN nothing is sent`() = runTest(testDispatcher) {
        // Given
        val viewModel = createViewModel()
        viewModel.onEvent(ChatUiEvent.OnInputChanged("   "))

        // When
        viewModel.onEvent(ChatUiEvent.OnSendClick)

        // Then
        assertTrue(coordinator.startedRequests.isEmpty())
    }

    @Test
    fun `GIVEN a conversation accepted by the server WHEN it streams THEN its messages are shown`() =
        runTest(testDispatcher) {
            // Given
            val viewModel = createViewModel()
            repository.messages.value = mapOf(
                "conversation-1" to listOf(
                    ChatMessageModel(
                        id = "message-1",
                        role = ChatRoleModel.ASSISTANT,
                        content = "Caim matou Abel por inveja.",
                        isStreaming = false,
                        isFailed = false,
                        createdAt = Instant.parse("2026-08-06T15:00:00Z"),
                    ),
                ),
            )
            viewModel.onEvent(ChatUiEvent.OnInputChanged("Por que?"))
            viewModel.onEvent(ChatUiEvent.OnSendClick)

            // When
            coordinator.accept("conversation-1")

            // Then
            assertEquals(
                listOf("message-1"),
                viewModel.uiState.value.messages
                    .map { it.id },
            )
            assertEquals("conversation-1", viewModel.uiState.value.activeConversationId)
        }

    @Test
    fun `GIVEN an exhausted quota WHEN it arrives THEN the input locks and sending is refused`() =
        runTest(testDispatcher) {
            // Given
            val viewModel = createViewModel()

            // When
            repository.quota.value = ChatQuotaModel(
                usedCount = 10,
                freeLimit = 10,
                isPro = false,
            )
            viewModel.onEvent(ChatUiEvent.OnInputChanged("Mais uma pergunta"))
            viewModel.onEvent(ChatUiEvent.OnSendClick)

            // Then
            assertEquals(ChatInputMode.LOCKED, viewModel.uiState.value.inputMode)
            assertTrue(coordinator.startedRequests.isEmpty())
        }

    @Test
    fun `GIVEN a free user with questions left WHEN quota arrives THEN the remaining count is shown`() =
        runTest(testDispatcher) {
            // Given
            val viewModel = createViewModel()

            // When
            repository.quota.value = ChatQuotaModel(
                usedCount = 7,
                freeLimit = 10,
                isPro = false,
            )

            // Then
            assertEquals(
                3,
                viewModel.uiState.value.quota
                    ?.remainingFree,
            )
            assertEquals(ChatInputMode.ENABLED, viewModel.uiState.value.inputMode)
        }

    @Test
    fun `GIVEN a pro user WHEN quota arrives THEN no quota footer is shown`() = runTest(testDispatcher) {
        // Given
        val viewModel = createViewModel()

        // When
        repository.quota.value = ChatQuotaModel(
            usedCount = 42,
            freeLimit = 10,
            isPro = true,
        )

        // Then
        assertNull(viewModel.uiState.value.quota)
        assertEquals(ChatInputMode.ENABLED, viewModel.uiState.value.inputMode)
    }

    @Test
    fun `GIVEN an answer streaming WHEN sending again THEN the text is kept`() = runTest(testDispatcher) {
        // Given
        val viewModel = createViewModel()
        viewModel.onEvent(ChatUiEvent.OnInputChanged("Primeira"))
        viewModel.onEvent(ChatUiEvent.OnSendClick)
        viewModel.onEvent(ChatUiEvent.OnInputChanged("Segunda"))

        // When
        viewModel.onEvent(ChatUiEvent.OnSendClick)

        // Then
        assertEquals(1, coordinator.startedRequests.size)
        assertEquals("Segunda", viewModel.uiState.value.input)
    }

    @Test
    fun `GIVEN a question just sent WHEN not echoed back yet THEN it shows locally`() = runTest(testDispatcher) {
        // Given
        val viewModel = createViewModel()
        viewModel.onEvent(ChatUiEvent.OnInputChanged("Por que Caim matou Abel?"))

        // When
        viewModel.onEvent(ChatUiEvent.OnSendClick)

        // Then
        assertEquals("Por que Caim matou Abel?", viewModel.uiState.value.visiblePendingQuestion)
        assertTrue(viewModel.uiState.value.isThinking)
    }

    @Test
    fun `GIVEN a rate-limited answer WHEN it fails THEN the input enters the cooldown state`() =
        runTest(testDispatcher) {
            // Given
            val viewModel = createViewModel()
            viewModel.onEvent(ChatUiEvent.OnInputChanged("Pergunta"))
            viewModel.onEvent(ChatUiEvent.OnSendClick)

            // When
            coordinator.fail(ChatSendFailureModel.RateLimited(retryAfterSeconds = 12))

            // Then
            assertEquals(ChatInputMode.COOLDOWN, viewModel.uiState.value.inputMode)
            assertEquals(12, viewModel.uiState.value.cooldownSeconds)
        }

    @Test
    fun `GIVEN the subscribe action WHEN clicked THEN the paywall click is tracked`() = runTest(testDispatcher) {
        // Given
        val viewModel = createViewModel()

        // When
        viewModel.onEvent(ChatUiEvent.OnSubscribeClick)

        // Then
        assertTrue(trackedEvents.any { it.first == AnalyticsEventNames.AI_CHAT_SUBSCRIBE_CLICKED })
    }

    @Test
    fun `GIVEN a conversation being renamed WHEN confirmed THEN the new title is persisted`() =
        runTest(testDispatcher) {
            // Given
            val viewModel = createViewModel()
            viewModel.onEvent(ChatUiEvent.OnRenameConversationClick("conversation-1"))
            viewModel.onEvent(ChatUiEvent.OnRenameDraftChanged("  Caim e Abel  "))

            // When
            viewModel.onEvent(ChatUiEvent.OnRenameConfirm)

            // Then
            assertEquals(listOf("conversation-1" to "Caim e Abel"), repository.renamed)
            assertNull(viewModel.uiState.value.history.renamingId)
        }

    @Test
    fun `GIVEN a blank rename WHEN confirmed THEN the old title is kept`() = runTest(testDispatcher) {
        // Given
        val viewModel = createViewModel()
        viewModel.onEvent(ChatUiEvent.OnRenameConversationClick("conversation-1"))
        viewModel.onEvent(ChatUiEvent.OnRenameDraftChanged("   "))

        // When
        viewModel.onEvent(ChatUiEvent.OnRenameConfirm)

        // Then
        assertTrue(repository.renamed.isEmpty())
    }

    @Test
    fun `GIVEN a conversation marked for deletion WHEN confirmed THEN it is deleted`() = runTest(testDispatcher) {
        // Given
        val viewModel = createViewModel()
        viewModel.onEvent(ChatUiEvent.OnDeleteConversationClick("conversation-1"))

        // When
        viewModel.onEvent(ChatUiEvent.OnDeleteConfirm)

        // Then
        assertEquals(listOf("conversation-1"), repository.deleted)
        assertNull(viewModel.uiState.value.history.deletingId)
    }

    @Test
    fun `GIVEN a conversation picked from the history WHEN clicked THEN its messages load and the drawer closes`() =
        runTest(testDispatcher) {
            // Given
            val viewModel = createViewModel()
            viewModel.onEvent(ChatUiEvent.OnHistoryClick)

            // When
            viewModel.onEvent(ChatUiEvent.OnConversationClick("conversation-1"))

            // Then
            assertEquals(listOf("conversation-1"), repository.loadedConversationIds)
            assertEquals(false, viewModel.uiState.value.history.isOpen)
            assertEquals("conversation-1", viewModel.uiState.value.activeConversationId)
        }

    @Test
    fun `GIVEN a conversation row WHEN toggling its actions twice THEN they open and close`() =
        runTest(testDispatcher) {
            // Given
            val viewModel = createViewModel()
            viewModel.onEvent(ChatUiEvent.OnConversationActionsToggle("conversation-1"))
            val expandedId = viewModel.uiState.value.history.expandedActionsId

            // When
            viewModel.onEvent(ChatUiEvent.OnConversationActionsToggle("conversation-1"))

            // Then
            assertEquals(
                expected = "conversation-1",
                actual = expandedId,
            )
            assertNull(viewModel.uiState.value.history.expandedActionsId)
        }

    @Test
    fun `GIVEN a conversation being renamed WHEN cancelled THEN the rename is dropped`() = runTest(testDispatcher) {
        // Given
        val viewModel = createViewModel()
        viewModel.onEvent(ChatUiEvent.OnRenameConversationClick("conversation-1"))
        viewModel.onEvent(ChatUiEvent.OnRenameDraftChanged("Caim"))

        // When
        viewModel.onEvent(ChatUiEvent.OnRenameCancel)

        // Then
        assertNull(viewModel.uiState.value.history.renamingId)
        assertEquals(
            expected = "",
            actual = viewModel.uiState.value.history.renameDraft,
        )
        assertTrue(repository.renamed.isEmpty())
    }

    @Test
    fun `GIVEN a conversation marked for deletion WHEN cancelled THEN it is kept`() = runTest(testDispatcher) {
        // Given
        val viewModel = createViewModel()
        viewModel.onEvent(ChatUiEvent.OnDeleteConversationClick("conversation-1"))

        // When
        viewModel.onEvent(ChatUiEvent.OnDeleteCancel)

        // Then
        assertNull(viewModel.uiState.value.history.deletingId)
        assertTrue(repository.deleted.isEmpty())
    }

    @Test
    fun `GIVEN a deletion the server refuses WHEN confirmed THEN the history is pulled again`() =
        runTest(testDispatcher) {
            // Given
            repository.deleteFailure = RuntimeException("offline")
            val viewModel = createViewModel()
            val refreshesBefore = repository.refreshedConversations
            viewModel.onEvent(ChatUiEvent.OnDeleteConversationClick("conversation-1"))

            // When
            viewModel.onEvent(ChatUiEvent.OnDeleteConfirm)

            // Then
            assertEquals(
                expected = refreshesBefore + 1,
                actual = repository.refreshedConversations,
            )
        }

    @Test
    fun `GIVEN the history WHEN typing a search THEN the query is kept`() = runTest(testDispatcher) {
        // Given
        val viewModel = createViewModel()

        // When
        viewModel.onEvent(ChatUiEvent.OnHistoryQueryChanged("caim"))

        // Then
        assertEquals(
            expected = "caim",
            actual = viewModel.uiState.value.history.query,
        )
    }

    @Test
    fun `GIVEN the open history WHEN dismissed THEN it closes`() = runTest(testDispatcher) {
        // Given
        val viewModel = createViewModel()
        viewModel.onEvent(ChatUiEvent.OnHistoryClick)

        // When
        viewModel.onEvent(ChatUiEvent.OnHistoryDismiss)

        // Then
        assertEquals(
            expected = false,
            actual = viewModel.uiState.value.history.isOpen,
        )
    }

    @Test
    fun `GIVEN a failed answer WHEN retrying THEN the coordinator retries it`() = runTest(testDispatcher) {
        // Given
        val viewModel = createViewModel()
        viewModel.onEvent(ChatUiEvent.OnInputChanged("Pergunta"))
        viewModel.onEvent(ChatUiEvent.OnSendClick)
        coordinator.fail(ChatSendFailureModel.Generic)

        // When
        viewModel.onEvent(ChatUiEvent.OnRetryClick)

        // Then
        assertEquals(
            expected = 1,
            actual = coordinator.retryCount,
        )
        assertNull(viewModel.uiState.value.failure)
    }

    @Test
    fun `GIVEN an unanswered question in the thread WHEN retrying THEN it is asked again`() = runTest(testDispatcher) {
        // Given
        repository.messages.value = mapOf(
            "conversation-1" to listOf(
                ChatMessageModel(
                    id = "question-1",
                    role = ChatRoleModel.USER,
                    content = SUGGESTION,
                    isStreaming = false,
                    isFailed = true,
                    createdAt = Instant.parse("2026-08-06T15:00:00Z"),
                ),
            ),
        )
        val viewModel = createViewModel()
        viewModel.onEvent(ChatUiEvent.OnConversationClick("conversation-1"))

        // When
        viewModel.onEvent(ChatUiEvent.OnRetryClick)

        // Then
        assertEquals(
            expected = SUGGESTION,
            actual = coordinator.startedRequests.single().message,
        )
        assertEquals(
            expected = "conversation-1",
            actual = coordinator.startedRequests.single().conversationId,
        )
    }

    @Test
    fun `GIVEN the day thread left for a new one WHEN reopening the day thread THEN its questions come back`() =
        runTest(testDispatcher) {
            // Given
            chatContext = readingContext()
            chatSuggestions = listOf(SUGGESTION)
            repository.conversations.value = listOf(conversation(planDay = readingPlanDay))
            val viewModel = createViewModel()
            viewModel.onEvent(ChatUiEvent.OnNewConversationClick)

            // When
            viewModel.onEvent(ChatUiEvent.OnConversationClick("day-conversation"))

            // Then
            assertEquals(
                expected = "Gênesis 4-7",
                actual = viewModel.uiState.value.contextLabel,
            )
            assertEquals(
                expected = listOf(SUGGESTION),
                actual = viewModel.uiState.value.suggestions,
            )
        }

    @Test
    fun `GIVEN a chat opened from a chapter study WHEN it loads THEN asks for the context of that chapter`() =
        runTest(testDispatcher) {
            // Given
            entrySource = ChatEntrySource.CHAPTER_STUDY
            chapterBookId = "GEN"
            chapterNumber = 3

            // When
            createViewModel()

            // Then
            assertEquals(
                expected = listOf(
                    ChatNavRoute(
                        source = ChatEntrySource.CHAPTER_STUDY,
                        dayNumber = null,
                        weekNumber = null,
                        readingPlanType = null,
                        bookId = "GEN",
                        chapterNumber = 3,
                    ),
                ),
                actual = requestedContextRoutes,
            )
        }

    private fun streamAnswer(tokens: List<String>) {
        tokens.forEach { content ->
            repository.messages.value = mapOf(
                CONVERSATION_ID to listOf(
                    question(),
                    answer(
                        content = content,
                        isStreaming = true,
                    ),
                ),
            )
        }
    }

    private fun question(): ChatMessageModel = ChatMessageModel(
        id = "question-1",
        role = ChatRoleModel.USER,
        content = SUGGESTION,
        isStreaming = false,
        isFailed = false,
        createdAt = Instant.parse("2026-08-06T15:00:00Z"),
    )

    private fun answer(
        content: String,
        isStreaming: Boolean,
    ): ChatMessageModel = ChatMessageModel(
        id = "answer-1",
        role = ChatRoleModel.ASSISTANT,
        content = content,
        isStreaming = isStreaming,
        isFailed = false,
        createdAt = Instant.parse("2026-08-06T15:00:01Z"),
    )

    private fun createViewModelWithSuggestion(): ChatViewModel {
        entrySource = ChatEntrySource.DAY_STUDY_QUESTIONS
        chatContext = readingContext()
        chatSuggestions = listOf(SUGGESTION)
        return createViewModel()
    }

    private fun conversation(planDay: ChatPlanDayModel?): ChatConversationModel = ChatConversationModel(
        id = "day-conversation",
        title = "Gênesis 4-7",
        preview = SUGGESTION,
        contextLabel = "Gênesis 4-7",
        planDay = planDay,
        updatedAt = Instant.parse("2026-08-11T10:00:00Z"),
    )

    private fun readingContext(): ChatContextModel = ChatContextModel(
        label = "Gênesis 4-7",
        passages = emptyList(),
        planDay = readingPlanDay,
    )

    private fun createViewModel(scope: CoroutineScope = CoroutineScope(testDispatcher)): ChatViewModel = ChatViewModel(
        draftAutosave = ChatDraftAutosave(
            saveDraft = SaveChatDraftUseCase(repository),
            applicationScope = ApplicationScope(scope),
        ),
        answerWait = ChatAnswerWait(),
        route = ChatNavRoute(
            source = entrySource,
            dayNumber = null,
            weekNumber = null,
            readingPlanType = null,
            bookId = chapterBookId,
            chapterNumber = chapterNumber,
        ),
        observeAuthenticatedUserId = { authenticatedUserId },
        getDefaultSuggestions = { defaultSuggestions },
        useCases = ChatUseCases(
            observeConversations = ObserveChatConversationsUseCase(repository),
            observeMessages = ObserveChatMessagesUseCase(repository),
            observeQuota = ObserveChatQuotaUseCase(repository),
            syncRemoteChanges = SyncChatRemoteChangesUseCase(FakeChatSyncCoordinator()),
            refreshConversations = RefreshChatConversationsUseCase(repository),
            loadMessages = LoadChatMessagesUseCase(repository),
            refreshQuota = RefreshChatQuotaUseCase(repository),
            renameConversation = RenameChatConversationUseCase(repository),
            deleteConversation = DeleteChatConversationUseCase(repository),
            getSuggestions = { chatSuggestions },
            observeDraft = ObserveChatDraftUseCase(repository),
            getContext = { route ->
                requestedContextRoutes += route
                chatContext
            },
        ),
        coordinator = coordinator,
        messageUiMapper = ChatMessageUiMapper(),
        conversationGroupMapper = ChatConversationGroupMapper(),
        navigator = navigator,
        trackEvent = { name, params -> trackedEvents += name to params },
    )

    private companion object {
        const val SUGGESTION = "Por que Caim matou Abel?"
        const val STARTER = "Resuma esta leitura"
        const val DAY_DRAFT_KEY = "day:CHRONOLOGICAL:1:4"
        const val CONVERSATION_ID = "day-conversation"
    }
}
