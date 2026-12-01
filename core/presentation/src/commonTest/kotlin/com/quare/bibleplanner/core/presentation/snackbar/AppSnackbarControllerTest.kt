package com.quare.bibleplanner.core.presentation.snackbar

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
internal class AppSnackbarControllerTest {
    private val firstMessage = AppSnackbarMessage.Text(
        text = "first",
        isDismissible = false,
    )
    private val secondMessage = AppSnackbarMessage.Resource(
        key = "second",
        loadText = { "second" },
        isDismissible = true,
    )
    private val thirdMessage = AppSnackbarMessage.Text(
        text = "third",
        isDismissible = true,
    )
    private val release = CompletableDeferred<Unit>()
    private val received = mutableListOf<AppSnackbarMessage>()
    private lateinit var controller: AppSnackbarController

    @Test
    fun `GIVEN an idle collector WHEN showing a message THEN the collector receives it`() = runTest {
        // Given
        prepareScenario()

        // When
        controller.show(secondMessage)
        runCurrent()

        // Then
        assertEquals(
            expected = listOf<AppSnackbarMessage>(secondMessage),
            actual = received,
        )
    }

    @Test
    fun `GIVEN an idle collector WHEN showing several messages THEN the collector receives them in order`() = runTest {
        // Given
        prepareScenario()

        // When
        controller.show(firstMessage)
        controller.show(secondMessage)
        controller.show(thirdMessage)
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(firstMessage, secondMessage, thirdMessage),
            actual = received,
        )
    }

    @Test
    fun `GIVEN messages shown during a busy collector WHEN it finishes THEN receives them in order`() = runTest {
        // Given
        prepareScenario(busyUntilReleased = true)
        controller.show(firstMessage)
        runCurrent()
        controller.show(secondMessage)
        controller.show(thirdMessage)

        // When
        release.complete(Unit)
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(firstMessage, secondMessage, thirdMessage),
            actual = received,
        )
    }

    @Test
    fun `GIVEN a busy collector WHEN showing another message THEN it waits instead of reaching the collector`() =
        runTest {
            // Given
            prepareScenario(busyUntilReleased = true)
            controller.show(firstMessage)
            runCurrent()

            // When
            controller.show(secondMessage)
            runCurrent()

            // Then
            assertEquals(
                expected = listOf<AppSnackbarMessage>(firstMessage),
                actual = received,
            )
        }

    @Test
    fun `GIVEN eight messages shown during a busy collector WHEN it finishes THEN receives all`() = runTest {
        // Given
        prepareScenario(busyUntilReleased = true)
        controller.show(firstMessage)
        runCurrent()
        val queued = numberedMessages(count = QUEUE_SIZE)
        queued.forEach(controller::show)

        // When
        release.complete(Unit)
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(firstMessage) + queued,
            actual = received,
        )
    }

    @Test
    fun `GIVEN nine messages shown during a busy collector WHEN it finishes THEN drops the ninth`() = runTest {
        // Given
        prepareScenario(busyUntilReleased = true)
        controller.show(firstMessage)
        runCurrent()
        val queued = numberedMessages(count = QUEUE_SIZE + 1)
        queued.forEach(controller::show)

        // When
        release.complete(Unit)
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(firstMessage) + queued.take(QUEUE_SIZE),
            actual = received,
        )
    }

    private fun numberedMessages(count: Int): List<AppSnackbarMessage> = List(count) { index ->
        AppSnackbarMessage.Text(
            text = "queued $index",
            isDismissible = false,
        )
    }

    private fun TestScope.prepareScenario(busyUntilReleased: Boolean = false) {
        controller = AppSnackbarController()
        backgroundScope.launch {
            controller.messages.collect { message ->
                received += message
                if (busyUntilReleased) release.await()
            }
        }
        runCurrent()
    }

    private companion object {
        const val QUEUE_SIZE = 8
    }
}
