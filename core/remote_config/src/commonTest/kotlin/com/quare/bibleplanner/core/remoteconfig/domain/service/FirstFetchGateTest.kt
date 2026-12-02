package com.quare.bibleplanner.core.remoteconfig.domain.service

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class FirstFetchGateTest {
    private val timeout = 5.seconds
    private val gate = FirstFetchGate(timeout = timeout)

    @Test
    fun `GIVEN the first fetch landed WHEN awaiting it THEN returns at once`() = runTest {
        // Given
        gate.completeFirstFetch()

        // When
        gate.awaitFirstFetch()

        // Then
        assertEquals(0L, currentTime)
    }

    @Test
    fun `GIVEN the first fetch never lands WHEN awaiting it THEN gives up after the timeout`() = runTest {
        // Given
        val startTime = currentTime

        // When
        gate.awaitFirstFetch()

        // Then
        assertEquals(timeout.inWholeMilliseconds, currentTime - startTime)
    }

    @Test
    fun `GIVEN a read already gave up WHEN awaiting again THEN returns at once`() = runTest {
        // Given
        gate.awaitFirstFetch()

        // When
        gate.awaitFirstFetch()

        // Then
        assertEquals(timeout.inWholeMilliseconds, currentTime)
    }

    @Test
    fun `GIVEN the first fetch lands before the timeout WHEN awaiting it THEN returns when it lands`() = runTest {
        // Given
        launch {
            delay(2.seconds)
            gate.completeFirstFetch()
        }

        // When
        gate.awaitFirstFetch()

        // Then
        assertEquals(2.seconds.inWholeMilliseconds, currentTime)
    }

    @Test
    fun `GIVEN a listener WHEN the first fetch lands THEN notifies it`() {
        // Given
        var notifications = 0
        gate.addListener { notifications++ }

        // When
        gate.completeFirstFetch()

        // Then
        assertEquals(1, notifications)
    }

    @Test
    fun `GIVEN a removed listener WHEN the first fetch lands THEN does not notify it`() {
        // Given
        var notifications = 0
        val listener: () -> Unit = { notifications++ }
        gate.addListener(listener)
        gate.removeListener(listener)

        // When
        gate.completeFirstFetch()

        // Then
        assertEquals(0, notifications)
    }

    @Test
    fun `GIVEN the first fetch already landed WHEN it is completed again THEN does not notify a second time`() {
        // Given
        var notifications = 0
        gate.addListener { notifications++ }
        gate.completeFirstFetch()

        // When
        gate.completeFirstFetch()

        // Then
        assertEquals(1, notifications)
    }
}
