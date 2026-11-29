package com.quare.bibleplanner.feature.daystudy.presentation.viewmodel

import com.quare.bibleplanner.core.daystudy.domain.model.DayStudyGenerationJob
import com.quare.bibleplanner.core.daystudy.domain.model.DayStudyGenerationStatus
import com.quare.bibleplanner.core.daystudy.testing.FakeDayStudyGenerationCoordinator
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.DayNavRoute
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyBackgroundGenerationUiEvent
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyBackgroundGenerationUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class DayStudyBackgroundGenerationViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val coordinator = FakeDayStudyGenerationCoordinator(pendingOpenKey = null)
    private val navigator = Navigator()
    private lateinit var viewModel: DayStudyBackgroundGenerationViewModel

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        viewModel = DayStudyBackgroundGenerationViewModel(
            generationCoordinator = coordinator,
            navigator = navigator,
            trackEvent = { _, _ -> },
        )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN a backgrounded job WHEN observing THEN it is shown`() = runTest(testDispatcher) {
        // Given
        val job = generatingJob(dayRoute)

        // When
        coordinator.jobsFlow.value = listOf(job)
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertTrue(state.isVisible)
        assertEquals(listOf(job), state.jobs)
    }

    @Test
    fun `GIVEN the job of the active day WHEN observing THEN it is suppressed`() = runTest(testDispatcher) {
        // Given
        val job = generatingJob(dayRoute)

        // When
        coordinator.jobsFlow.value = listOf(job)
        coordinator.activeKeyFlow.value = job.key
        advanceUntilIdle()

        // Then
        assertFalse(viewModel.uiState.value.isVisible)
    }

    @Test
    fun `GIVEN a dismissed job WHEN observing THEN it is suppressed`() = runTest(testDispatcher) {
        // Given
        val job = generatingJob(dayRoute)

        // When
        coordinator.jobsFlow.value = listOf(job)
        coordinator.dismissedKeysFlow.value = setOf(job.key)
        advanceUntilIdle()

        // Then
        assertFalse(viewModel.uiState.value.isVisible)
    }

    @Test
    fun `GIVEN a failed job WHEN observing THEN it is suppressed`() = runTest(testDispatcher) {
        // Given
        val failedJob = generatingJob(dayRoute).copy(
            status = DayStudyGenerationStatus.Failed(
                isLimitReached = false,
                isOffline = false,
            ),
        )

        // When
        coordinator.jobsFlow.value = listOf(failedJob)
        advanceUntilIdle()

        // Then
        assertFalse(viewModel.uiState.value.isVisible)
    }

    @Test
    fun `GIVEN a shown job WHEN it goes away THEN it hides but keeps the last jobs for the exit animation`() =
        runTest(testDispatcher) {
            // Given
            val job = generatingJob(dayRoute)
            coordinator.jobsFlow.value = listOf(job)
            advanceUntilIdle()

            // When
            coordinator.jobsFlow.value = emptyList()
            advanceUntilIdle()

            // Then
            val state = viewModel.uiState.value
            assertFalse(state.isVisible)
            assertEquals(listOf(job), state.jobs)
        }

    @Test
    fun `GIVEN a generating job WHEN open is clicked THEN requests open and navigates to the day route`() =
        runTest(testDispatcher) {
            // Given
            val job = generatingJob(dayRoute)
            val commands = mutableListOf<NavigationCommand>()
            backgroundScope.launch { navigator.commands.collect { commands += it } }

            // When
            viewModel.onEvent(DayStudyBackgroundGenerationUiEvent.OnOpenClick(job))
            advanceUntilIdle()

            // Then
            assertEquals(listOf(job.key), coordinator.requestedOpenKeys)
            assertEquals(
                listOf<NavigationCommand>(NavigationCommand.Navigate(job.dayRoute)),
                commands,
            )
        }

    @Test
    fun `GIVEN the card WHEN dismiss is clicked THEN dismisses each key from the card`() = runTest(testDispatcher) {
        // When
        viewModel.onEvent(DayStudyBackgroundGenerationUiEvent.OnDismissClick(listOf("key-a", "key-b")))

        // Then
        assertEquals(listOf("key-a", "key-b"), coordinator.dismissedFromCardKeys)
    }

    @Test
    fun `GIVEN a native UI watches the state WHEN a job goes to the background THEN receives the shown card`() =
        runTest(testDispatcher) {
            // Given
            val job = generatingJob(dayRoute)
            val states = mutableListOf<DayStudyBackgroundGenerationUiState>()
            viewModel.stateWatcher.observe { states += it }

            // When
            coordinator.jobsFlow.value = listOf(job)
            advanceUntilIdle()

            // Then
            assertFalse(states.first().isVisible)
            assertEquals(
                DayStudyBackgroundGenerationUiState(
                    isVisible = true,
                    jobs = listOf(job),
                ),
                states.last(),
            )
        }

    private fun generatingJob(route: DayNavRoute): DayStudyGenerationJob = DayStudyGenerationJob(
        key = "${route.readingPlanType}|${route.weekNumber}|${route.dayNumber}",
        label = "Gênesis 1",
        dayRoute = route,
        phase = null,
        status = DayStudyGenerationStatus.Generating,
    )

    private val dayRoute = DayNavRoute(
        dayNumber = 1,
        weekNumber = 1,
        readingPlanType = "ONE_YEAR",
    )
}
