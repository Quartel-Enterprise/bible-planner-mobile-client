package com.quare.bibleplanner.e2e

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.v2.runComposeUiTest
import com.quare.bibleplanner.e2e.harness.E2eApp
import com.quare.bibleplanner.e2e.harness.E2eWindow
import com.quare.bibleplanner.e2e.harness.awaitGone
import com.quare.bibleplanner.e2e.harness.awaitNode
import com.quare.bibleplanner.e2e.harness.awaitText
import com.quare.bibleplanner.e2e.harness.click
import com.quare.bibleplanner.e2e.harness.clickDescription
import com.quare.bibleplanner.e2e.harness.clickText
import kotlin.test.AfterTest
import kotlin.test.Test

/** The native reader's "More options" menu: its shortcuts flip the reading modes and its entries open their screens. */
@OptIn(ExperimentalTestApi::class)
internal class NativeReaderMoreOptionsFlowUiTest {
    private val app = E2eApp(e2ePlatform = nativeE2ePlatform)
    private val rulerCloseButton = hasContentDescription("Turn off the reading ruler")

    @AfterTest
    fun tearDown() {
        app.stop()
    }

    @Test
    fun `GIVEN a chapter open on a phone WHEN choosing the reading ruler THEN the ruler shows`() =
        runComposeUiTest {
            // Given
            prepareScenario(window = E2eWindow.PORTRAIT)
            openChapterThree()

            // When
            chooseOption("Reading ruler")

            // Then
            awaitNode(rulerCloseButton)
        }

    @Test
    fun `GIVEN the ruler turned on from the menu WHEN choosing the reading ruler again THEN the ruler goes away`() =
        runComposeUiTest {
            // Given
            prepareScenario(window = E2eWindow.PORTRAIT)
            openChapterThree()
            chooseOption("Reading ruler")
            awaitNode(rulerCloseButton)

            // When
            chooseOption("Reading ruler")

            // Then
            awaitGone(rulerCloseButton)
        }

    @Test
    fun `GIVEN a chapter open WHEN choosing annotations in the menu THEN opens the annotations screen`() =
        runComposeUiTest {
            // Given
            prepareScenario(window = E2eWindow.PORTRAIT)
            openChapterThree()

            // When
            chooseOption("Annotations")

            // Then
            awaitGone(hasText("WEB Gn 3:1"))
            awaitText("Annotations")
        }

    @Test
    fun `GIVEN a wide window WHEN choosing annotations in the menu THEN opens the annotations screen`() =
        runComposeUiTest {
            // Given
            prepareScenario(window = E2eWindow.WIDE)
            openChapterThree()

            // When
            chooseOption("Annotations")

            // Then
            awaitGone(hasText("WEB Gn 3:1"))
            awaitText("Annotations")
        }

    private fun ComposeUiTest.chooseOption(option: String) {
        clickDescription("More options")
        clickText(option)
    }

    private fun ComposeUiTest.openChapterThree() {
        clickText("Books")
        clickText("Genesis")
        click(hasText("3") and hasClickAction())
        awaitText("WEB Gn 3:1")
    }

    private suspend fun ComposeUiTest.prepareScenario(window: E2eWindow) {
        with(app) {
            launch(
                window = window,
                arrange = {},
            )
        }
    }
}
