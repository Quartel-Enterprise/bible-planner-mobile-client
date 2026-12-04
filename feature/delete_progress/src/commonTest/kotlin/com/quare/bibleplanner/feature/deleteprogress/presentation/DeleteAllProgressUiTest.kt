package com.quare.bibleplanner.feature.deleteprogress.presentation

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import bibleplanner.feature.delete_progress.generated.resources.Res
import bibleplanner.feature.delete_progress.generated.resources.delete
import bibleplanner.feature.delete_progress.generated.resources.delete_all_progress_error
import bibleplanner.feature.delete_progress.generated.resources.delete_all_progress_keeps_account
import bibleplanner.feature.delete_progress.generated.resources.delete_all_progress_keeps_preferences
import bibleplanner.feature.delete_progress.generated.resources.delete_all_progress_message
import bibleplanner.feature.delete_progress.generated.resources.delete_all_progress_message_signed_out
import com.quare.bibleplanner.feature.deleteprogress.presentation.model.DeleteAllProgressUiState
import com.quare.bibleplanner.ui.testing.setUiTestContent
import org.jetbrains.compose.resources.getString
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
internal class DeleteAllProgressUiTest {
    @Test
    fun `GIVEN a failed reset WHEN back on the confirmation THEN shows the error and keeps the delete action`() =
        runComposeUiTest {
            // Given
            prepareScenario(hasError = true)

            // When
            waitForIdle()

            // Then
            onNodeWithText(getString(Res.string.delete_all_progress_error)).assertIsDisplayed()
            onNodeWithText(getString(Res.string.delete)).assertIsDisplayed()
        }

    @Test
    fun `GIVEN no failed reset WHEN on the confirmation THEN shows no error`() = runComposeUiTest {
        // Given
        prepareScenario(hasError = false)

        // When
        waitForIdle()

        // Then
        onNodeWithText(getString(Res.string.delete_all_progress_error)).assertDoesNotExist()
    }

    @Test
    fun `GIVEN a signed in user WHEN on the confirmation THEN says the cloud copy goes and the account stays`() =
        runComposeUiTest {
            // Given
            prepareScenario(isSignedIn = true)

            // When
            waitForIdle()

            // Then
            onNodeWithText(getString(Res.string.delete_all_progress_message)).assertIsDisplayed()
            onNodeWithText(getString(Res.string.delete_all_progress_keeps_account)).assertIsDisplayed()
        }

    @Test
    fun `GIVEN nobody signed in WHEN on the confirmation THEN mentions neither the cloud nor an account`() =
        runComposeUiTest {
            // Given
            prepareScenario(isSignedIn = false)

            // When
            waitForIdle()

            // Then
            onNodeWithText(getString(Res.string.delete_all_progress_message_signed_out)).assertIsDisplayed()
            onNodeWithText(getString(Res.string.delete_all_progress_keeps_preferences)).assertIsDisplayed()
            onNodeWithText(getString(Res.string.delete_all_progress_message)).assertDoesNotExist()
            onNodeWithText(getString(Res.string.delete_all_progress_keeps_account)).assertDoesNotExist()
        }

    private fun ComposeUiTest.prepareScenario(
        hasError: Boolean = false,
        isSignedIn: Boolean = true,
    ) {
        setUiTestContent {
            DeleteAllProgressScreen(
                uiState = DeleteAllProgressUiState.Idle(isSignedIn = isSignedIn),
                hasError = hasError,
                onEvent = {},
            )
        }
    }
}
