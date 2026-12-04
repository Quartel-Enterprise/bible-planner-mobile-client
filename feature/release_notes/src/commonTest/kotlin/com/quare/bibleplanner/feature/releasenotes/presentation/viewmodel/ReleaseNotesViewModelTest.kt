package com.quare.bibleplanner.feature.releasenotes.presentation.viewmodel

import com.quare.bibleplanner.core.date.DateRepresentation
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.feature.releasenotes.domain.model.ReleaseNoteModel
import com.quare.bibleplanner.feature.releasenotes.domain.usecase.RefreshReleaseNotes
import com.quare.bibleplanner.feature.releasenotes.presentation.factory.ReleaseNotesUiStateFactory
import com.quare.bibleplanner.feature.releasenotes.presentation.model.ReleaseNotesTab
import com.quare.bibleplanner.feature.releasenotes.presentation.model.ReleaseNotesUiAction
import com.quare.bibleplanner.feature.releasenotes.presentation.model.ReleaseNotesUiEvent
import com.quare.bibleplanner.feature.releasenotes.presentation.model.ReleaseNotesUiState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

@OptIn(ExperimentalCoroutinesApi::class)
internal class ReleaseNotesViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var viewModel: ReleaseNotesViewModel
    private lateinit var actions: List<ReleaseNotesUiAction>
    private lateinit var commands: List<NavigationCommand>
    private lateinit var trackedEvents: List<Pair<String, Map<String, Any>>>

    private val firstNote = ReleaseNoteModel(
        version = "0.0.1",
        changes = listOf("First change"),
        dateRepresentation = null,
    )
    private val secondNote = ReleaseNoteModel(
        version = "0.0.2",
        changes = listOf("Second change"),
        dateRepresentation = DateRepresentation.Yesterday,
    )
    private val upcomingNote = ReleaseNoteModel(
        version = "999.0.0",
        changes = listOf("Something new"),
        dateRepresentation = null,
    )

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN release notes WHEN opening THEN shows them on the latest tab`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        val state = viewModel.uiState.value

        // Then
        assertEquals(ReleaseNotesTab.LATEST, assertIs<ReleaseNotesUiState.Success>(state).currentTab)
    }

    @Test
    fun `GIVEN the notes fail to load WHEN opening THEN shows the error state`() = runTest(testDispatcher) {
        // Given
        prepareScenario(result = Result.failure(IllegalStateException("boom")))

        // When
        val state = viewModel.uiState.value

        // Then
        assertEquals(ReleaseNotesUiState.Error, state)
    }

    @Test
    fun `GIVEN the latest tab WHEN selecting the past versions tab THEN switches to it and tracks it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(ReleaseNotesUiEvent.OnTabSelected(ReleaseNotesTab.PAST_VERSIONS))

            // Then
            assertEquals(
                ReleaseNotesTab.PAST_VERSIONS,
                assertIs<ReleaseNotesUiState.Success>(viewModel.uiState.value).currentTab,
            )
            assertEquals(
                AnalyticsEventNames.RELEASE_NOTES_TAB_SELECTED to
                    mapOf<String, Any>(AnalyticsParams.TAB to "past_versions"),
                trackedEvents.single(),
            )
        }

    @Test
    fun `GIVEN the latest tab WHEN selecting it again THEN tracks nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(ReleaseNotesUiEvent.OnTabSelected(ReleaseNotesTab.LATEST))

        // Then
        assertEquals(
            expected = emptyList(),
            actual = trackedEvents,
        )
    }

    @Test
    fun `GIVEN the error state WHEN selecting a tab THEN keeps the error state`() = runTest(testDispatcher) {
        // Given
        prepareScenario(result = Result.failure(IllegalStateException("boom")))

        // When
        viewModel.onEvent(ReleaseNotesUiEvent.OnTabSelected(ReleaseNotesTab.PAST_VERSIONS))

        // Then
        assertEquals(ReleaseNotesUiState.Error, viewModel.uiState.value)
    }

    @Test
    fun `GIVEN the release notes WHEN going back THEN navigates back`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(ReleaseNotesUiEvent.OnBackClicked)

        // Then
        assertEquals(listOf<NavigationCommand>(NavigationCommand.NavigateBack), commands)
        assertEquals(AnalyticsEventNames.RELEASE_NOTES_BACK_CLICKED to emptyMap(), trackedEvents.single())
    }

    @Test
    fun `GIVEN the release notes WHEN opening all releases on GitHub THEN opens the releases page`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(ReleaseNotesUiEvent.OnGithubAllReleasesClicked)

            // Then
            assertEquals(
                listOf<ReleaseNotesUiAction>(ReleaseNotesUiAction.OpenUrl(RELEASES_URL)),
                actions,
            )
        }

    @Test
    fun `GIVEN a version WHEN opening it on GitHub THEN opens the page of that release tag`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(ReleaseNotesUiEvent.OnGithubVersionClicked("2.8.5"))

            // Then
            assertEquals(
                listOf<ReleaseNotesUiAction>(ReleaseNotesUiAction.OpenUrl("$RELEASES_URL/tag/2.8.5")),
                actions,
            )
            assertEquals(
                AnalyticsEventNames.GITHUB_RELEASE_OPENED to mapOf<String, Any>(AnalyticsParams.VERSION to "2.8.5"),
                trackedEvents.single(),
            )
        }

    @Test
    fun `GIVEN the release notes WHEN watching the state THEN delivers the loaded notes`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        val watchedStates = mutableListOf<ReleaseNotesUiState>()

        // When
        viewModel.stateWatcher.observe { watchedStates += it }

        // Then
        assertIs<ReleaseNotesUiState.Success>(watchedStates.last())
        assertEquals(viewModel.uiState.value, watchedStates.last())
    }

    @Test
    fun `GIVEN the actions are watched WHEN opening all releases on GitHub THEN delivers the releases page`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(collectActions = false)
            val watchedActions = mutableListOf<ReleaseNotesUiAction>()
            viewModel.actionWatcher.observe { watchedActions += it }

            // When
            viewModel.onEvent(ReleaseNotesUiEvent.OnGithubAllReleasesClicked)

            // Then
            assertEquals(listOf<ReleaseNotesUiAction>(ReleaseNotesUiAction.OpenUrl(RELEASES_URL)), watchedActions)
        }

    @Test
    fun `GIVEN no notes emitted yet WHEN opening THEN shows the loading state`() = runTest(testDispatcher) {
        // Given
        prepareScenario(notes = MutableSharedFlow())

        // When
        val state = viewModel.uiState.value

        // Then
        assertEquals(ReleaseNotesUiState.Loading, state)
    }

    @Test
    fun `GIVEN the refresh has not answered yet WHEN opening THEN already shows the notes`() = runTest(testDispatcher) {
        // Given
        prepareScenario(refresh = { awaitCancellation() })

        // When
        val state = viewModel.uiState.value

        // Then
        assertEquals(firstNote, assertIs<ReleaseNotesUiState.Success>(state).latestRelease)
    }

    @Test
    fun `GIVEN the screen WHEN opening THEN refreshes the feed once`() = runTest(testDispatcher) {
        // Given
        var refreshCount = 0
        prepareScenario(
            refresh = {
                refreshCount++
                Result.success(Unit)
            },
        )

        // When
        val state = viewModel.uiState.value

        // Then
        assertIs<ReleaseNotesUiState.Success>(state)
        assertEquals(1, refreshCount)
    }

    @Test
    fun `GIVEN the refresh fails WHEN opening THEN keeps the notes on screen`() = runTest(testDispatcher) {
        // Given
        prepareScenario(refresh = { Result.failure(IllegalStateException("offline")) })

        // When
        val state = viewModel.uiState.value

        // Then
        assertEquals(firstNote, assertIs<ReleaseNotesUiState.Success>(state).latestRelease)
    }

    @Test
    fun `GIVEN the notes on screen WHEN the refreshed notes arrive THEN shows the new notes`() =
        runTest(testDispatcher) {
            // Given
            val notes = MutableSharedFlow<List<ReleaseNoteModel>>()
            prepareScenario(notes = notes)
            notes.emit(listOf(firstNote))

            // When
            notes.emit(listOf(secondNote, firstNote))

            // Then
            val state = assertIs<ReleaseNotesUiState.Success>(viewModel.uiState.value)
            assertEquals(secondNote, state.latestRelease)
            assertEquals(listOf(firstNote), state.pastReleases)
        }

    @Test
    fun `GIVEN the past versions tab selected WHEN the refreshed notes arrive THEN stays on that tab`() =
        runTest(testDispatcher) {
            // Given
            val notes = MutableSharedFlow<List<ReleaseNoteModel>>()
            prepareScenario(notes = notes)
            notes.emit(listOf(firstNote))
            viewModel.onEvent(ReleaseNotesUiEvent.OnTabSelected(ReleaseNotesTab.PAST_VERSIONS))

            // When
            notes.emit(listOf(secondNote, firstNote))

            // Then
            val state = assertIs<ReleaseNotesUiState.Success>(viewModel.uiState.value)
            assertEquals(ReleaseNotesTab.PAST_VERSIONS, state.currentTab)
            assertEquals(secondNote, state.latestRelease)
        }

    @Test
    fun `GIVEN the upcoming tab selected WHEN the new notes still have upcoming versions THEN stays on that tab`() =
        runTest(testDispatcher) {
            // Given
            val notes = MutableSharedFlow<List<ReleaseNoteModel>>()
            prepareScenario(notes = notes)
            notes.emit(listOf(upcomingNote, firstNote))
            viewModel.onEvent(ReleaseNotesUiEvent.OnTabSelected(ReleaseNotesTab.UPCOMING))

            // When
            notes.emit(listOf(upcomingNote, secondNote, firstNote))

            // Then
            assertEquals(
                ReleaseNotesTab.UPCOMING,
                assertIs<ReleaseNotesUiState.Success>(viewModel.uiState.value).currentTab,
            )
        }

    @Test
    fun `GIVEN the upcoming tab selected WHEN the new notes have no upcoming version THEN goes back to the latest`() =
        runTest(testDispatcher) {
            // Given
            val notes = MutableSharedFlow<List<ReleaseNoteModel>>()
            prepareScenario(notes = notes)
            notes.emit(listOf(upcomingNote, firstNote))
            viewModel.onEvent(ReleaseNotesUiEvent.OnTabSelected(ReleaseNotesTab.UPCOMING))

            // When
            notes.emit(listOf(secondNote, firstNote))

            // Then
            val state = assertIs<ReleaseNotesUiState.Success>(viewModel.uiState.value)
            assertEquals(ReleaseNotesTab.LATEST, state.currentTab)
            assertEquals(listOf(ReleaseNotesTab.PAST_VERSIONS, ReleaseNotesTab.LATEST), state.availableTabs)
        }

    @Test
    fun `GIVEN the notes on screen WHEN observing fails afterwards THEN shows the error state`() =
        runTest(testDispatcher) {
            // Given
            val failure = CompletableDeferred<Unit>()
            prepareScenario(
                notes = flow {
                    emit(listOf(firstNote))
                    failure.await()
                    throw IllegalStateException("boom")
                },
            )

            // When
            failure.complete(Unit)

            // Then
            assertEquals(ReleaseNotesUiState.Error, viewModel.uiState.value)
        }

    private fun TestScope.prepareScenario(
        collectActions: Boolean = true,
        result: Result<List<ReleaseNoteModel>> = Result.success(listOf(firstNote)),
        notes: Flow<List<ReleaseNoteModel>> = flow { emit(result.getOrThrow()) },
        refresh: RefreshReleaseNotes = RefreshReleaseNotes { Result.success(Unit) },
    ) {
        val navigator = Navigator()
        val recordedEvents = mutableListOf<Pair<String, Map<String, Any>>>()
        trackedEvents = recordedEvents
        commands = mutableListOf<NavigationCommand>().also { collected ->
            backgroundScope.launch { navigator.commands.collect { collected += it } }
        }
        viewModel = ReleaseNotesViewModel(
            uiStateFactory = ReleaseNotesUiStateFactory(),
            observeReleaseNotes = { notes },
            refreshReleaseNotes = refresh,
            navigator = navigator,
            platform = Platform.Android,
            trackEvent = { name, params -> recordedEvents += name to params },
        )
        // Why: the actions come through a channel, so a second collector would take some of the watcher's.
        actions = mutableListOf<ReleaseNotesUiAction>().also { collected ->
            if (collectActions) backgroundScope.launch { viewModel.uiAction.collect { collected += it } }
        }
    }

    private companion object {
        const val RELEASES_URL = "https://github.com/Quartel-Enterprise/bible-planner-client/releases"
    }
}
