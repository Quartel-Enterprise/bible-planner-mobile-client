package com.quare.bibleplanner.feature.editprofile.presentation

import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.profile.domain.model.AvatarSource
import com.quare.bibleplanner.core.profile.domain.model.UserProfile
import com.quare.bibleplanner.core.profile.domain.usecase.ObserveUserProfile
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.feature.editprofile.presentation.model.EditNameUiAction
import com.quare.bibleplanner.feature.editprofile.presentation.model.EditNameUiEvent
import com.quare.bibleplanner.feature.editprofile.presentation.viewmodel.EditNameViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOf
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
import kotlin.test.assertTrue

class EditNameViewModelTest {
    private val navigator = Navigator()
    private val commands = mutableListOf<NavigationCommand>()
    private val trackedEvents = mutableListOf<String>()
    private lateinit var updatedNames: MutableList<String>

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        updatedNames = mutableListOf()
        commands.clear()
        trackedEvents.clear()
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN a name with surrounding spaces WHEN saving THEN saves the trimmed name and closes the dialog`() =
        runTest {
            // When
            val actions = actionsAfter(EditNameUiEvent.OnSaveClick("  Outro Nome  "))

            // Then
            assertEquals(listOf<NavigationCommand>(NavigationCommand.NavigateBack), commands)
            assertEquals(listOf("Outro Nome"), updatedNames)
            assertEquals(listOf<EditNameUiAction>(EditNameUiAction.NotifyNameUpdated), actions)
        }

    @Test
    fun `GIVEN an unchanged name WHEN saving THEN dismisses without saving`() = runTest {
        // When
        val actions = actionsAfter(EditNameUiEvent.OnSaveClick(CURRENT_NAME))

        // Then
        assertTrue(actions.isEmpty())
        assertEquals(listOf<NavigationCommand>(NavigationCommand.NavigateBack), commands)
        assertTrue(updatedNames.isEmpty())
    }

    @Test
    fun `GIVEN a name differing only by surrounding spaces WHEN saving THEN dismisses without saving`() = runTest {
        // When
        val actions = actionsAfter(EditNameUiEvent.OnSaveClick("  $CURRENT_NAME  "))

        // Then
        assertTrue(actions.isEmpty())
        assertEquals(listOf<NavigationCommand>(NavigationCommand.NavigateBack), commands)
        assertTrue(updatedNames.isEmpty())
    }

    @Test
    fun `GIVEN a blank name WHEN saving THEN does not save it`() = runTest {
        // When
        val actions = actionsAfter(EditNameUiEvent.OnSaveClick("   "))

        // Then
        assertTrue(actions.isEmpty())
        assertEquals(listOf<NavigationCommand>(NavigationCommand.NavigateBack), commands)
        assertTrue(updatedNames.isEmpty())
    }

    @Test
    fun `GIVEN the name dialog WHEN cancelling THEN closes it without saving`() = runTest {
        // When
        val actions = actionsAfter(EditNameUiEvent.OnCancel)

        // Then
        assertTrue(actions.isEmpty())
        assertEquals(listOf<NavigationCommand>(NavigationCommand.NavigateBack), commands)
        assertTrue(updatedNames.isEmpty())
        assertEquals(listOf(AnalyticsEventNames.PROFILE_NAME_EDIT_CANCELLED), trackedEvents)
    }

    @Test
    fun `GIVEN a save in flight WHEN cancelling THEN closes once and does not track a cancel`() = runTest {
        // When
        val actions = actionsAfter(
            EditNameUiEvent.OnSaveClick("Outro Nome"),
            EditNameUiEvent.OnCancel,
        )

        // Then
        assertEquals(listOf<NavigationCommand>(NavigationCommand.NavigateBack), commands)
        assertEquals(listOf("Outro Nome"), updatedNames)
        assertEquals(listOf<EditNameUiAction>(EditNameUiAction.NotifyNameUpdated), actions)
        assertEquals(listOf(AnalyticsEventNames.PROFILE_NAME_UPDATED), trackedEvents)
    }

    @Test
    fun `GIVEN the name dialog WHEN cancelling twice THEN closes once and tracks one cancel`() = runTest {
        // When
        actionsAfter(
            EditNameUiEvent.OnCancel,
            EditNameUiEvent.OnCancel,
        )

        // Then
        assertEquals(listOf<NavigationCommand>(NavigationCommand.NavigateBack), commands)
        assertEquals(listOf(AnalyticsEventNames.PROFILE_NAME_EDIT_CANCELLED), trackedEvents)
    }

    private suspend fun TestScope.actionsAfter(vararg events: EditNameUiEvent): List<EditNameUiAction> {
        val viewModel = EditNameViewModel(
            observeUserProfile = ObserveUserProfile { flowOf(profile()) },
            updateDisplayName = { name -> updatedNames.add(name) },
            navigator = navigator,
            trackEvent = { name, _ -> trackedEvents += name },
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { navigator.commands.collect(commands::add) }
        val actions = mutableListOf<EditNameUiAction>()
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiAction.collect(actions::add)
        }
        events.forEach(viewModel::onEvent)
        advanceUntilIdle()
        job.cancel()
        return actions
    }

    private fun profile(): UserProfile = UserProfile(
        userId = "user-id",
        displayName = CURRENT_NAME,
        email = "user@example.com",
        avatar = AvatarSource.None,
        hasVisiblePhoto = false,
        hasProviderPhoto = true,
        isUsingProviderPhoto = true,
        provider = "google",
    )

    private companion object {
        const val CURRENT_NAME = "Current Name"
    }
}
