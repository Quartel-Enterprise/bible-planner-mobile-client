package com.quare.bibleplanner.e2e

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import com.quare.bibleplanner.e2e.harness.E2eApp
import com.quare.bibleplanner.e2e.harness.E2eWindow
import com.quare.bibleplanner.e2e.harness.awaitNode
import com.quare.bibleplanner.e2e.harness.awaitText
import com.quare.bibleplanner.e2e.harness.clickText
import kotlin.test.AfterTest
import kotlin.test.Test

/**
 * The native book screen asks before it throws a finished book's progress away: cancelling keeps every chapter
 * read, confirming unmarks them all.
 */
@OptIn(ExperimentalTestApi::class)
internal class NativeBookUnmarkAllFlowUiTest {
    private val app = E2eApp(e2ePlatform = nativeE2ePlatform)

    @AfterTest
    fun tearDown() {
        app.stop()
    }

    @Test
    fun `GIVEN a finished book WHEN cancelling the unmark question THEN every chapter stays read`() = runComposeUiTest {
        // Given
        prepareScenario(window = E2eWindow.PORTRAIT)
        finishTheBook()

        // When
        clickText("Mark all as unread")
        awaitText("Mark all as unread?")
        clickText("Cancel")

        // Then
        awaitNode(bookReadCount(readChapters = BOOK_CHAPTERS))
    }

    @Test
    fun `GIVEN a finished book WHEN confirming the unmark question THEN no chapter stays read`() = runComposeUiTest {
        // Given
        prepareScenario(window = E2eWindow.PORTRAIT)
        finishTheBook()

        // When
        clickText("Mark all as unread")
        clickText("Unmark")

        // Then
        awaitNode(bookReadCount(readChapters = 0))
    }

    @Test
    fun `GIVEN a wide window WHEN confirming the unmark question THEN no chapter stays read`() = runComposeUiTest {
        // Given
        prepareScenario(window = E2eWindow.WIDE)
        finishTheBook()

        // When
        clickText("Mark all as unread")
        clickText("Unmark")

        // Then
        awaitNode(bookReadCount(readChapters = 0))
    }

    private fun ComposeUiTest.finishTheBook() {
        clickText("Books")
        clickText("Genesis")
        awaitNode(bookReadCount(readChapters = 0))
        clickText("Mark all as read")
        awaitNode(bookReadCount(readChapters = BOOK_CHAPTERS))
    }

    private suspend fun ComposeUiTest.prepareScenario(window: E2eWindow) {
        with(app) {
            launch(
                window = window,
                arrange = {},
            )
        }
    }

    private companion object {
        const val BOOK_CHAPTERS = 50
    }
}
