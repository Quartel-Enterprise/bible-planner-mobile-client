package com.quare.bibleplanner.feature.login.presentation

import com.quare.bibleplanner.feature.login.domain.model.LoginProvider
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

internal class NativeSignInFlowsTest {
    private lateinit var nativeSignInFlows: NativeSignInFlows
    private lateinit var startedFlows: MutableList<String>

    @Test
    fun `GIVEN registered flows WHEN starting Google THEN starts only the Google flow`() = runTest {
        // Given
        prepareScenario()
        val flows = flowsNamed(sheet = "sheet")
        nativeSignInFlows.register(flows)

        // When
        nativeSignInFlows.start(LoginProvider.GOOGLE)

        // Then
        assertEquals(listOf("sheet GOOGLE"), startedFlows)
    }

    @Test
    fun `GIVEN registered flows WHEN starting Apple THEN starts only the Apple flow`() = runTest {
        // Given
        prepareScenario()
        val flows = flowsNamed(sheet = "sheet")
        nativeSignInFlows.register(flows)

        // When
        nativeSignInFlows.start(LoginProvider.APPLE)

        // Then
        assertEquals(listOf("sheet APPLE"), startedFlows)
    }

    @Test
    fun `GIVEN nothing registered WHEN starting THEN throws IllegalStateException`() = runTest {
        // Given
        prepareScenario()

        // When
        val result = runCatching { nativeSignInFlows.start(LoginProvider.GOOGLE) }

        // Then
        assertIs<IllegalStateException>(result.exceptionOrNull())
    }

    @Test
    fun `GIVEN the current flows unregistered WHEN starting THEN throws without starting any flow`() = runTest {
        // Given
        prepareScenario()
        val flows = flowsNamed(sheet = "sheet")
        nativeSignInFlows.register(flows)
        nativeSignInFlows.unregister(flows)

        // When
        val result = runCatching { nativeSignInFlows.start(LoginProvider.GOOGLE) }

        // Then
        assertIs<IllegalStateException>(result.exceptionOrNull())
        assertEquals(emptyList(), startedFlows)
    }

    @Test
    fun `GIVEN a newer sheet registered WHEN unregistering the stale flows THEN keeps the newer flows`() = runTest {
        // Given
        prepareScenario()
        val oldFlows = flowsNamed(sheet = "old")
        val newFlows = flowsNamed(sheet = "new")
        nativeSignInFlows.register(oldFlows)
        nativeSignInFlows.register(newFlows)
        nativeSignInFlows.unregister(oldFlows)

        // When
        nativeSignInFlows.start(LoginProvider.GOOGLE)

        // Then
        assertEquals(listOf("new GOOGLE"), startedFlows)
    }

    @Test
    fun `GIVEN a newer sheet registered WHEN unregistering the newer flows THEN no flow is startable`() = runTest {
        // Given
        prepareScenario()
        val oldFlows = flowsNamed(sheet = "old")
        val newFlows = flowsNamed(sheet = "new")
        nativeSignInFlows.register(oldFlows)
        nativeSignInFlows.register(newFlows)
        nativeSignInFlows.unregister(newFlows)

        // When
        val result = runCatching { nativeSignInFlows.start(LoginProvider.APPLE) }

        // Then
        assertIs<IllegalStateException>(result.exceptionOrNull())
        assertEquals(emptyList(), startedFlows)
    }

    @Test
    fun `GIVEN flows registered again after another registration WHEN starting THEN starts the latest flows`() =
        runTest {
            // Given
            prepareScenario()
            nativeSignInFlows.register(flowsNamed(sheet = "old"))
            nativeSignInFlows.register(flowsNamed(sheet = "new"))

            // When
            nativeSignInFlows.start(LoginProvider.APPLE)

            // Then
            assertEquals(listOf("new APPLE"), startedFlows)
        }

    private fun flowsNamed(sheet: String): Map<LoginProvider, suspend () -> Unit> =
        LoginProvider.entries.associateWith { provider -> { startedFlows += "$sheet $provider" } }

    private fun prepareScenario() {
        nativeSignInFlows = NativeSignInFlows()
        startedFlows = mutableListOf()
    }
}
