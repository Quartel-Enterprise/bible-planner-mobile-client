package com.quare.bibleplanner.core.presentation.snackbar

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class AppSnackbarMessageTest {
    private var loadTextCalls = 0
    private lateinit var message: AppSnackbarMessage

    @Test
    fun `GIVEN a Text message WHEN resolving its text THEN returns the text it holds`() = runTest {
        // Given
        prepareScenario(text = "Plan saved")

        // When
        val resolved = message.resolveText()

        // Then
        assertEquals(
            expected = "Plan saved",
            actual = resolved,
        )
    }

    @Test
    fun `GIVEN a Text message with an empty text WHEN resolving its text THEN returns the empty string`() = runTest {
        // Given
        prepareScenario(text = "")

        // When
        val resolved = message.resolveText()

        // Then
        assertEquals(
            expected = "",
            actual = resolved,
        )
    }

    @Test
    fun `GIVEN a Resource message WHEN resolving its text THEN returns what loadText loads`() = runTest {
        // Given
        prepareScenario(loadedTexts = listOf("Signed in"))

        // When
        val resolved = message.resolveText()

        // Then
        assertEquals(
            expected = "Signed in",
            actual = resolved,
        )
    }

    @Test
    fun `GIVEN a loadText lambda WHEN building a Resource message THEN does not call loadText`() {
        // Given
        val loadText: suspend () -> String = {
            loadTextCalls++
            "Signed in"
        }

        // When
        message = AppSnackbarMessage.Resource(
            key = "key",
            loadText = loadText,
            isDismissible = false,
        )

        // Then
        assertEquals(
            expected = 0,
            actual = loadTextCalls,
        )
    }

    @Test
    fun `GIVEN a Resource message resolved once WHEN resolving it again THEN calls loadText again`() = runTest {
        // Given
        prepareScenario(loadedTexts = listOf("first load", "second load"))
        message.resolveText()

        // When
        val resolved = message.resolveText()

        // Then
        assertEquals(
            expected = "second load",
            actual = resolved,
        )
        assertEquals(
            expected = 2,
            actual = loadTextCalls,
        )
    }

    @Test
    fun `GIVEN a dismissible Text message WHEN reading isDismissible THEN is true`() {
        // Given
        prepareScenario(
            text = "Plan saved",
            isDismissible = true,
        )

        // When
        val isDismissible = message.isDismissible

        // Then
        assertTrue(isDismissible)
    }

    @Test
    fun `GIVEN a dismissible Resource message WHEN reading isDismissible THEN is true`() {
        // Given
        prepareScenario(
            loadedTexts = listOf("Signed in"),
            isDismissible = true,
        )

        // When
        val isDismissible = message.isDismissible

        // Then
        assertTrue(isDismissible)
    }

    @Test
    fun `GIVEN a non dismissible Resource message WHEN reading isDismissible THEN is false`() {
        // Given
        prepareScenario(
            loadedTexts = listOf("Signed in"),
            isDismissible = false,
        )

        // When
        val isDismissible = message.isDismissible

        // Then
        assertFalse(isDismissible)
    }

    private fun prepareScenario(
        text: String,
        isDismissible: Boolean = false,
    ) {
        message = AppSnackbarMessage.Text(
            text = text,
            isDismissible = isDismissible,
        )
    }

    private fun prepareScenario(
        loadedTexts: List<String>,
        isDismissible: Boolean = false,
    ) {
        message = AppSnackbarMessage.Resource(
            key = "key",
            loadText = { loadedTexts[loadTextCalls++] },
            isDismissible = isDismissible,
        )
    }
}
