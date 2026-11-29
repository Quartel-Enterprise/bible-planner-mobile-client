package com.quare.bibleplanner.feature.editprofile.presentation

import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.EditNameNavRoute
import com.quare.bibleplanner.core.model.route.EditPhotoSourceNavRoute
import com.quare.bibleplanner.core.model.route.EditProfileNavRoute
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.feature.editprofile.presentation.model.EditProfileUiAction
import com.quare.bibleplanner.feature.editprofile.presentation.model.EditProfileUiEvent
import com.quare.bibleplanner.feature.editprofile.presentation.viewmodel.EditProfileViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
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

class EditProfileViewModelTest {
    private val navigator = Navigator()
    private val closeSheet: NavigationCommand = NavigationCommand.NavigateBackFrom(EditProfileNavRoute)
    private val trackedEvents = mutableListOf<String>()
    private val viewModel = EditProfileViewModel(
        navigator = navigator,
        trackEvent = { name, _ -> trackedEvents += name },
    )

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN the edit profile sheet WHEN changing the name THEN replaces the sheet with the name dialog`() = runTest {
        // When
        val actions = actionsAfter(EditProfileUiEvent.OnChangeNameClick)

        // Then
        assertEquals(listOf(EditProfileUiAction(EditNameNavRoute)), actions)
    }

    @Test
    fun `GIVEN the edit profile sheet WHEN changing the image THEN replaces the sheet with the photo sheet`() =
        runTest {
            // When
            val actions = actionsAfter(EditProfileUiEvent.OnChangeImageClick)

            // Then
            assertEquals(listOf(EditProfileUiAction(EditPhotoSourceNavRoute)), actions)
        }

    @Test
    fun `GIVEN the edit profile sheet WHEN closing THEN tracks the dismissal and navigates back`() = runTest {
        // When
        val commands = commandsAfter(EditProfileUiEvent.OnClose)

        // Then
        assertEquals(listOf(closeSheet), commands)
        assertEquals(listOf(AnalyticsEventNames.EDIT_PROFILE_DISMISSED), trackedEvents)
    }

    @Test
    fun `GIVEN a closed edit profile sheet WHEN it reports another close THEN ignores it`() = runTest {
        // When
        val commands = commandsAfter(EditProfileUiEvent.OnClose, EditProfileUiEvent.OnClose)

        // Then
        assertEquals(listOf(closeSheet), commands)
        assertEquals(listOf(AnalyticsEventNames.EDIT_PROFILE_DISMISSED), trackedEvents)
    }

    @Test
    fun `GIVEN a sheet that gave way to the name dialog WHEN it reports a close THEN ignores it`() = runTest {
        // When
        val commands = commandsAfter(EditProfileUiEvent.OnChangeNameClick, EditProfileUiEvent.OnClose)

        // Then
        assertEquals(emptyList<NavigationCommand>(), commands)
        assertFalse(AnalyticsEventNames.EDIT_PROFILE_DISMISSED in trackedEvents)
    }

    private suspend fun TestScope.commandsAfter(vararg events: EditProfileUiEvent): List<NavigationCommand> {
        val commands = mutableListOf<NavigationCommand>()
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            navigator.commands.collect(commands::add)
        }
        events.forEach(viewModel::onEvent)
        advanceUntilIdle()
        job.cancel()
        return commands
    }

    private suspend fun TestScope.actionsAfter(event: EditProfileUiEvent): List<EditProfileUiAction> {
        val actions = mutableListOf<EditProfileUiAction>()
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiAction.collect(actions::add)
        }
        viewModel.onEvent(event)
        advanceUntilIdle()
        job.cancel()
        return actions
    }
}
