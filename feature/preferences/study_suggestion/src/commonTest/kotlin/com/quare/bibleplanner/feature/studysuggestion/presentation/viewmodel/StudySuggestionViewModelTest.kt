package com.quare.bibleplanner.feature.studysuggestion.presentation.viewmodel

import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.loginwarning.LoginWarningReason
import com.quare.bibleplanner.core.model.route.LoginWarningNavRoute
import com.quare.bibleplanner.core.preferences.studysuggestion.domain.model.StudySuggestionMode
import com.quare.bibleplanner.core.preferences.studysuggestion.domain.model.StudySuggestionSettingsModel
import com.quare.bibleplanner.feature.studysuggestion.presentation.factory.StudySuggestionUiStateFactory
import com.quare.bibleplanner.feature.studysuggestion.presentation.model.StudySuggestionMessage
import com.quare.bibleplanner.feature.studysuggestion.presentation.model.StudySuggestionUiAction
import com.quare.bibleplanner.feature.studysuggestion.presentation.model.StudySuggestionUiEvent
import com.quare.bibleplanner.feature.studysuggestion.presentation.model.StudySuggestionUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import software.quare.loadable.Loadable
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal class StudySuggestionViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var viewModel: StudySuggestionViewModel
    private val navigator = Navigator()
    private lateinit var commands: List<NavigationCommand>
    private lateinit var actions: List<StudySuggestionUiAction>
    private lateinit var enabledCalls: MutableList<Boolean>
    private lateinit var modeCalls: MutableList<StudySuggestionMode>
    private lateinit var syncCalls: MutableList<Boolean>

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN stored settings WHEN observing the state THEN exposes them as loaded`() = runTest(testDispatcher) {
        // Given
        prepareScenario(
            settings = StudySuggestionSettingsModel(
                isEnabled = true,
                mode = StudySuggestionMode.BANNER,
            ),
            isSyncEnabled = true,
            isLoggedIn = true,
        )

        // When
        runCurrent()

        // Then
        val state = viewModel.uiState.value
        assertEquals(
            expected = Loadable.Loaded(
                StudySuggestionSettingsModel(
                    isEnabled = true,
                    mode = StudySuggestionMode.BANNER,
                ),
            ),
            actual = state.settings,
        )
        assertTrue(state.isSyncEnabled)
        assertTrue(state.isLoggedIn)
    }

    @Test
    fun `GIVEN the sheet WHEN turning the suggestion off THEN persists it and confirms with a snackbar`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(StudySuggestionUiEvent.OnToggleClick(false))
            runCurrent()

            // Then
            assertEquals(
                expected = listOf(false),
                actual = enabledCalls,
            )
            assertEquals(
                expected = StudySuggestionUiAction.ShowSnackbar(StudySuggestionMessage.DISABLED),
                actual = actions.last(),
            )
        }

    @Test
    fun `GIVEN the sheet WHEN turning the suggestion on THEN persists it and confirms with a snackbar`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(StudySuggestionUiEvent.OnToggleClick(true))
            runCurrent()

            // Then
            assertEquals(
                expected = listOf(true),
                actual = enabledCalls,
            )
            assertEquals(
                expected = StudySuggestionUiAction.ShowSnackbar(StudySuggestionMessage.ENABLED),
                actual = actions.last(),
            )
        }

    @Test
    fun `GIVEN the suggestion enabled WHEN picking a mode THEN persists the mode`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(StudySuggestionUiEvent.OnModeClick(StudySuggestionMode.BANNER))
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(StudySuggestionMode.BANNER),
            actual = modeCalls,
        )
    }

    @Test
    fun `GIVEN the suggestion disabled WHEN tapping a mode THEN only explains how to unlock it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(StudySuggestionUiEvent.OnBlockedModeClick)
            runCurrent()

            // Then
            assertTrue(modeCalls.isEmpty())
            assertEquals(
                expected = StudySuggestionUiAction.ShowSnackbar(StudySuggestionMessage.MODE_BLOCKED),
                actual = actions.last(),
            )
        }

    @Test
    fun `GIVEN a logged in user WHEN flipping the sync toggle THEN persists the sync flag`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(StudySuggestionUiEvent.SyncToggleClicked(true))
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(true),
            actual = syncCalls,
        )
    }

    @Test
    fun `GIVEN a logged out user WHEN tapping the blocked sync toggle THEN opens the login warning`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(isLoggedIn = false)

            // When
            viewModel.onEvent(StudySuggestionUiEvent.SyncToggleBlockedClicked)
            runCurrent()

            // Then
            assertTrue(syncCalls.isEmpty())
            assertEquals(
                expected = NavigationCommand.Navigate(
                    LoginWarningNavRoute(LoginWarningReason.Preferences.StudySuggestion.key),
                ),
                actual = commands.last(),
            )
        }

    @Test
    fun `GIVEN the sheet WHEN dismissing THEN navigates back`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(StudySuggestionUiEvent.OnDismiss)
        runCurrent()

        // Then
        assertEquals(
            expected = NavigationCommand.NavigateBack,
            actual = commands.last(),
        )
    }

    @Test
    fun `GIVEN stored settings WHEN watching the state THEN delivers them as loaded`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        val watchedStates = mutableListOf<StudySuggestionUiState>()

        // When
        viewModel.stateWatcher.observe { watchedStates += it }
        runCurrent()

        // Then
        assertEquals(
            expected = Loadable.Loaded(
                StudySuggestionSettingsModel(
                    isEnabled = true,
                    mode = StudySuggestionMode.DIALOG,
                ),
            ),
            actual = watchedStates.last().settings,
        )
    }

    @Test
    fun `GIVEN the actions are watched WHEN turning the suggestion on THEN delivers the confirmation`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val watchedActions = mutableListOf<StudySuggestionUiAction>()
            viewModel.actionWatcher.observe { watchedActions += it }

            // When
            viewModel.onEvent(StudySuggestionUiEvent.OnToggleClick(isNewValueOn = true))
            runCurrent()

            // Then
            assertEquals(
                expected = listOf<StudySuggestionUiAction>(
                    StudySuggestionUiAction.ShowSnackbar(StudySuggestionMessage.ENABLED),
                ),
                actual = watchedActions,
            )
        }

    private fun TestScope.prepareScenario(
        settings: StudySuggestionSettingsModel = StudySuggestionSettingsModel(
            isEnabled = true,
            mode = StudySuggestionMode.DIALOG,
        ),
        isSyncEnabled: Boolean = false,
        isLoggedIn: Boolean = true,
    ) {
        enabledCalls = mutableListOf()
        modeCalls = mutableListOf()
        syncCalls = mutableListOf()
        viewModel = StudySuggestionViewModel(
            uiStateFactory = StudySuggestionUiStateFactory(
                observeStudySuggestionSettings = { flowOf(settings) },
                getStudySuggestionSyncEnabledFlow = { flowOf(isSyncEnabled) },
                observeAuthenticatedUserId = { flowOf(if (isLoggedIn) "user-id" else null) },
            ),
            setStudySuggestionEnabled = { isEnabled -> enabledCalls += isEnabled },
            setStudySuggestionMode = { mode -> modeCalls += mode },
            setStudySuggestionSyncEnabled = { enabled -> syncCalls += enabled },
            navigator = navigator,
            trackEvent = { _, _ -> },
        )
        actions = mutableListOf<StudySuggestionUiAction>().also { collected ->
            backgroundScope.launch { viewModel.uiAction.collect { collected += it } }
        }
        commands = mutableListOf<NavigationCommand>().also { collected ->
            backgroundScope.launch { navigator.commands.collect { collected += it } }
        }
        backgroundScope.launch { viewModel.uiState.collect { } }
    }
}
