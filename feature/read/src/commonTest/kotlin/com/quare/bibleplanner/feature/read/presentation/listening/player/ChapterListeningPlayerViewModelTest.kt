package com.quare.bibleplanner.feature.read.presentation.listening.player

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningAccessModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningAllowanceModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningDayModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSegmentModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningStatusModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningVerseModel
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.GetListeningTimeUseCase
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.model.route.PaywallTeaserNavRoute
import com.quare.bibleplanner.core.model.route.PaywallTeaserReason
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.studyunlock.domain.store.StudyUnlockResultStore
import com.quare.bibleplanner.feature.read.fake.FakeChapterListeningController
import com.quare.bibleplanner.feature.read.fixture.listeningSession
import com.quare.bibleplanner.feature.read.presentation.listening.ChapterListeningGate
import com.quare.bibleplanner.feature.read.presentation.listening.ListeningPlaybackActions
import com.quare.bibleplanner.feature.read.presentation.listening.mapper.ListeningPlayerUiModelMapper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

@OptIn(ExperimentalCoroutinesApi::class)
internal class ChapterListeningPlayerViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val genesisOne = ChapterLocationModel(
        bookId = BookId.GEN,
        chapterNumber = 1,
    )
    private val genesisTwo = ChapterLocationModel(
        bookId = BookId.GEN,
        chapterNumber = 2,
    )
    private val genesisThree = ChapterLocationModel(
        bookId = BookId.GEN,
        chapterNumber = 3,
    )

    private val speedOptions = listOf(0.75f, 1f, 1.25f, 1.5f, 2f)

    private lateinit var viewModel: ChapterListeningPlayerViewModel
    private lateinit var controller: FakeChapterListeningController
    private lateinit var commands: MutableList<NavigationCommand>
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN a chapter being read WHEN opening the player THEN shows its neighbours and settings`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(session = listeningSession(chapter = genesisTwo))

            // When
            val state = viewModel.uiState.value

            // Then
            assertEquals(genesisOne, state.previousChapter)
            assertEquals(genesisThree, state.nextChapter)
            assertEquals(1f, state.speed)
            assertTrue(state.isAutoNextEnabled)
            assertEquals(
                ListeningSleepTimerUiModel(
                    selectedOption = ListeningSleepTimerOption.OFF,
                    remaining = null,
                ),
                state.sleepTimer,
            )
        }

    @Test
    fun `GIVEN the reading of today with auto next turned off WHEN opening the player THEN shows it off`() =
        runTest(testDispatcher) {
            // Given
            val day = ListeningDayModel(
                location = PlanDayLocationModel(
                    weekNumber = 1,
                    dayNumber = 1,
                    readingPlanType = ReadingPlanType.BOOKS,
                ),
                segments = listOf(genesisOne, genesisThree).map { chapter ->
                    ListeningSegmentModel(
                        chapter = chapter,
                        startVerse = null,
                        endVerse = null,
                    )
                },
            )
            prepareScenario(
                session = listeningSession(
                    chapter = genesisOne,
                    day = day,
                ),
            )
            controller.state.update { state -> state.copy(settings = state.settings.copy(isAutoNextEnabled = false)) }

            // When
            val state = viewModel.uiState.value

            // Then
            assertFalse(state.isAutoNextEnabled)
        }

    @Test
    fun `GIVEN sleep timers WHEN observing THEN shows the chosen option and the time left`() = runTest(testDispatcher) {
        // Given
        prepareScenario(session = listeningSession(chapter = genesisOne))
        controller.state.update {
            it.copy(
                sleepTimer = ListeningSleepTimerModel.Countdown(
                    option = ListeningSleepTimerOption.FIFTEEN_MINUTES,
                    remaining = 10.minutes,
                ),
            )
        }
        val countdown = viewModel.uiState.value.sleepTimer

        // When
        controller.state.update { it.copy(sleepTimer = ListeningSleepTimerModel.EndOfChapter) }

        // Then
        assertEquals(
            ListeningSleepTimerUiModel(
                selectedOption = ListeningSleepTimerOption.FIFTEEN_MINUTES,
                remaining = 10.minutes,
            ),
            countdown,
        )
        assertEquals(
            ListeningSleepTimerUiModel(
                selectedOption = ListeningSleepTimerOption.END_OF_CHAPTER,
                remaining = null,
            ),
            viewModel.uiState.value.sleepTimer,
        )
    }

    @Test
    fun `GIVEN the player open WHEN listening stops THEN closes it`() = runTest(testDispatcher) {
        // Given
        prepareScenario(session = listeningSession(chapter = genesisOne))

        // When
        controller.setSession(null)

        // Then
        assertEquals(listOf<NavigationCommand>(NavigationCommand.NavigateBack), commands)
    }

    @Test
    fun `GIVEN the player controls WHEN using them THEN drives the player`() = runTest(testDispatcher) {
        // Given
        prepareScenario(session = listeningSession(chapter = genesisTwo))

        // When
        listOf(
            ChapterListeningPlayerUiEvent.OnPlayPauseClick,
            ChapterListeningPlayerUiEvent.OnPreviousVerseClick,
            ChapterListeningPlayerUiEvent.OnNextVerseClick,
            ChapterListeningPlayerUiEvent.OnPreviousChapterClick,
            ChapterListeningPlayerUiEvent.OnNextChapterClick,
            ChapterListeningPlayerUiEvent.OnSeek(1f),
            ChapterListeningPlayerUiEvent.OnSpeedClick(1.25f),
            ChapterListeningPlayerUiEvent.OnSleepTimerClick(ListeningSleepTimerOption.END_OF_CHAPTER),
            ChapterListeningPlayerUiEvent.OnAutoNextToggle(false),
            ChapterListeningPlayerUiEvent.OnWordHighlightToggle(false),
        ).forEach(viewModel::onEvent)

        // Then
        assertEquals(
            listOf(
                "togglePlayPause",
                "previousVerse",
                "nextVerse",
                "moveToAdjacentChapter:1:true",
                "moveToAdjacentChapter:3:true",
                "skipToVerse:1",
                "setSpeed:1.25",
                "setSleepTimer:end_of_chapter",
                "setAutoNextEnabled:false",
                "setWordHighlightEnabled:false",
            ),
            controller.calls,
        )
        assertTrue(
            trackedEvents.contains(
                "chapter_listening_control_clicked" to mapOf<String, Any>("control" to "pause", "surface" to "player"),
            ),
        )
    }

    @Test
    fun `GIVEN a locked next chapter WHEN skipping to it THEN asks to unlock it and keeps playing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                session = listeningSession(chapter = genesisTwo),
                access = ChapterListeningAccessModel.LimitReached(
                    ListeningAllowanceModel(
                        hasRewardedUnlocks = true,
                        hasFreeUnlocks = true,
                    ),
                ),
            )

            // When
            viewModel.onEvent(ChapterListeningPlayerUiEvent.OnNextChapterClick)

            // Then
            assertTrue(controller.calls.isEmpty())
            assertEquals(
                listOf<NavigationCommand>(
                    NavigationCommand.Navigate(PaywallTeaserNavRoute(PaywallTeaserReason.CHAPTER_LISTENING_LIMIT)),
                ),
                commands,
            )
        }

    @Test
    fun `GIVEN a paused chapter WHEN skipping to a locked one THEN moves without spending an unlock`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                session = listeningSession(
                    chapter = genesisTwo,
                    status = ListeningStatusModel.PAUSED,
                ),
                access = ChapterListeningAccessModel.LimitReached(
                    ListeningAllowanceModel(
                        hasRewardedUnlocks = true,
                        hasFreeUnlocks = true,
                    ),
                ),
            )

            // When
            viewModel.onEvent(ChapterListeningPlayerUiEvent.OnNextChapterClick)

            // Then
            assertEquals(listOf("moveToAdjacentChapter:3:false"), controller.calls)
            assertTrue(commands.isEmpty())
        }

    @Test
    fun `GIVEN the last chapter of the order WHEN skipping forward THEN does nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario(session = listeningSession(chapter = genesisThree))

        // When
        viewModel.onEvent(ChapterListeningPlayerUiEvent.OnNextChapterClick)

        // Then
        assertTrue(controller.calls.isEmpty())
    }

    @Test
    fun `GIVEN the next chapter locked WHEN unlocking from the player THEN continues into it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                session = listeningSession(
                    chapter = genesisOne,
                    status = ListeningStatusModel.NEXT_LOCKED,
                    lockedChapter = genesisTwo,
                ),
            )

            // When
            viewModel.onEvent(ChapterListeningPlayerUiEvent.OnUnlockClick)

            // Then
            assertEquals(listOf("continueLockedChapter"), controller.calls)
        }

    @Test
    fun `GIVEN the player open WHEN dismissing it THEN goes back`() = runTest(testDispatcher) {
        // Given
        prepareScenario(session = listeningSession(chapter = genesisOne))

        // When
        viewModel.onEvent(ChapterListeningPlayerUiEvent.OnDismiss)

        // Then
        assertEquals(listOf<NavigationCommand>(NavigationCommand.NavigateBack), commands)
    }

    @Test
    fun `GIVEN a chapter of eleven verses WHEN seeking to the start THEN skips to the first verse`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(session = listeningSession(chapter = genesisOne).withVerseCount(11))

            // When
            viewModel.onEvent(ChapterListeningPlayerUiEvent.OnSeek(0f))

            // Then
            assertEquals(listOf("skipToVerse:0"), controller.calls)
        }

    @Test
    fun `GIVEN a chapter of eleven verses WHEN seeking to the end THEN skips to the last verse`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(session = listeningSession(chapter = genesisOne).withVerseCount(11))

            // When
            viewModel.onEvent(ChapterListeningPlayerUiEvent.OnSeek(1f))

            // Then
            assertEquals(listOf("skipToVerse:10"), controller.calls)
        }

    @Test
    fun `GIVEN a chapter of eleven verses WHEN seeking past the end THEN skips to the last verse`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(session = listeningSession(chapter = genesisOne).withVerseCount(11))

            // When
            viewModel.onEvent(ChapterListeningPlayerUiEvent.OnSeek(1.5f))

            // Then
            assertEquals(listOf("skipToVerse:10"), controller.calls)
        }

    @Test
    fun `GIVEN a chapter of eleven verses WHEN seeking before the start THEN skips to the first verse`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(session = listeningSession(chapter = genesisOne).withVerseCount(11))

            // When
            viewModel.onEvent(ChapterListeningPlayerUiEvent.OnSeek(-0.5f))

            // Then
            assertEquals(listOf("skipToVerse:0"), controller.calls)
        }

    @Test
    fun `GIVEN a chapter of eleven verses WHEN seeking to a middle fraction THEN skips to the verse it truncates to`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(session = listeningSession(chapter = genesisOne).withVerseCount(11))

            // When
            viewModel.onEvent(ChapterListeningPlayerUiEvent.OnSeek(0.37f))

            // Then
            assertEquals(listOf("skipToVerse:3"), controller.calls)
        }

    @Test
    fun `GIVEN nothing playing WHEN seeking THEN skips nowhere`() = runTest(testDispatcher) {
        // Given
        prepareScenario(session = null)

        // When
        viewModel.onEvent(ChapterListeningPlayerUiEvent.OnSeek(0.5f))

        // Then
        assertTrue(controller.calls.isEmpty())
    }

    @Test
    fun `GIVEN a chapter whose verses are not loaded yet WHEN seeking THEN skips nowhere`() = runTest(testDispatcher) {
        // Given
        prepareScenario(session = listeningSession(chapter = genesisOne).withVerseCount(0))

        // When
        viewModel.onEvent(ChapterListeningPlayerUiEvent.OnSeek(0.5f))

        // Then
        assertTrue(controller.calls.isEmpty())
    }

    @Test
    fun `GIVEN a single verse chapter WHEN seeking near the end THEN skips to its only verse`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(session = listeningSession(chapter = genesisOne).withVerseCount(1))

            // When
            viewModel.onEvent(ChapterListeningPlayerUiEvent.OnSeek(0.9f))

            // Then
            assertEquals(listOf("skipToVerse:0"), controller.calls)
        }

    @Test
    fun `GIVEN the controller not collected yet WHEN opening the player THEN already offers every speed`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                session = listeningSession(chapter = genesisTwo),
                isMainDispatcherPaused = true,
            )

            // When
            val state = viewModel.uiState.value

            // Then
            assertNull(state.previousChapter)
            assertEquals(speedOptions, state.speedOptions)
        }

    @Test
    fun `GIVEN the player open WHEN the speed changes THEN still offers every speed`() = runTest(testDispatcher) {
        // Given
        prepareScenario(session = listeningSession(chapter = genesisOne))

        // When
        controller.state.update { it.copy(settings = it.settings.copy(speed = 2f)) }

        // Then
        assertEquals(2f, viewModel.uiState.value.speed)
        assertEquals(speedOptions, viewModel.uiState.value.speedOptions)
    }

    @Test
    fun `GIVEN the player inside the side panel WHEN listening stops THEN stays with no player to show`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                session = listeningSession(chapter = genesisOne),
                isEmbedded = true,
            )

            // When
            controller.setSession(null)

            // Then
            assertTrue(commands.isEmpty())
            assertNull(viewModel.uiState.value.player)
        }

    @Test
    fun `GIVEN nothing playing WHEN the player inside the side panel is created THEN stays with no player to show`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                session = null,
                isEmbedded = true,
            )

            // When
            val state = viewModel.uiState.value

            // Then
            assertTrue(commands.isEmpty())
            assertNull(state.player)
        }

    @Test
    fun `GIVEN the player inside the side panel WHEN dismissing it THEN does not go back`() = runTest(testDispatcher) {
        // Given
        prepareScenario(
            session = listeningSession(chapter = genesisOne),
            isEmbedded = true,
        )

        // When
        viewModel.onEvent(ChapterListeningPlayerUiEvent.OnDismiss)

        // Then
        assertTrue(commands.isEmpty())
    }

    private fun TestScope.prepareScenario(
        session: ListeningSessionModel?,
        access: ChapterListeningAccessModel = ChapterListeningAccessModel.Open,
        isMainDispatcherPaused: Boolean = false,
        isEmbedded: Boolean = false,
    ) {
        if (isMainDispatcherPaused) {
            Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        }
        controller = FakeChapterListeningController(
            session = session,
            readingOrder = listOf(genesisOne, genesisTwo, genesisThree),
        )
        commands = mutableListOf()
        trackedEvents = mutableListOf()
        val navigator = Navigator()
        backgroundScope.launch { navigator.commands.collect { command -> commands += command } }
        val gate = ChapterListeningGate(
            getChapterListeningAccess = { access },
            recordChapterListeningUnlock = { },
            prepareRewardedUnlockOffer = { false },
            checkRewardedUnlockEnabled = { true },
            studyUnlockResultStore = StudyUnlockResultStore(),
            navigator = navigator,
            trackEvent = { name, params -> trackedEvents += name to params },
        )
        val trackEvent = TrackEvent { name, params -> trackedEvents += name to params }
        viewModel = ViewModelProvider.create(
            store = ViewModelStore(),
            factory = viewModelFactory {
                initializer {
                    ChapterListeningPlayerViewModel(
                        isEmbedded = isEmbedded,
                        controller = controller,
                        gate = gate,
                        playbackActions = ListeningPlaybackActions(
                            controller = controller,
                            gate = gate,
                            navigator = navigator,
                            trackEvent = trackEvent,
                            getAuthenticatedUserId = { null },
                        ),
                        navigator = navigator,
                        playerUiModelMapper = ListeningPlayerUiModelMapper(GetListeningTimeUseCase()),
                        trackEvent = trackEvent,
                    )
                }
            },
        )[ChapterListeningPlayerViewModel::class]
    }
}

private fun ListeningSessionModel.withVerseCount(count: Int): ListeningSessionModel = copy(
    verses = List(count) { index ->
        ListeningVerseModel(
            number = index + 1,
            text = "verse ${index + 1}",
            start = Duration.ZERO,
            end = Duration.ZERO,
            words = emptyList(),
        )
    },
)
