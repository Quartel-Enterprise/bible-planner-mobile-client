package com.quare.bibleplanner.feature.login.presentation

import com.quare.bibleplanner.feature.login.domain.model.LoginProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

internal class NativeSignInStarterTest {
    private lateinit var starter: NativeSignInStarter
    private lateinit var nativeSignInFlows: NativeSignInFlows
    private lateinit var startedProviders: MutableList<LoginProvider>
    private lateinit var registeredFlows: Map<LoginProvider, suspend () -> Unit>

    @Test
    fun `GIVEN a composed sheet WHEN starting Google THEN starts only the Google flow and succeeds`() = runTest {
        // Given
        prepareScenario()

        // When
        val result = starter(LoginProvider.GOOGLE)

        // Then
        assertTrue(result.isSuccess)
        assertEquals(listOf(LoginProvider.GOOGLE), startedProviders)
    }

    @Test
    fun `GIVEN a composed sheet WHEN starting Apple THEN starts only the Apple flow and succeeds`() = runTest {
        // Given
        prepareScenario()

        // When
        val result = starter(LoginProvider.APPLE)

        // Then
        assertTrue(result.isSuccess)
        assertEquals(listOf(LoginProvider.APPLE), startedProviders)
    }

    @Test
    fun `GIVEN no sheet composed WHEN starting THEN returns a failure`() = runTest {
        // Given
        prepareScenario(isSheetComposed = false)

        // When
        val result = starter(LoginProvider.GOOGLE)

        // Then
        assertIs<IllegalStateException>(result.exceptionOrNull())
    }

    @Test
    fun `GIVEN the sheet disposed WHEN starting THEN returns a failure without starting any flow`() = runTest {
        // Given
        prepareScenario()
        nativeSignInFlows.unregister(registeredFlows)

        // When
        val result = starter(LoginProvider.APPLE)

        // Then
        assertIs<IllegalStateException>(result.exceptionOrNull())
        assertEquals(emptyList(), startedProviders)
    }

    @Test
    fun `GIVEN a flow that throws WHEN starting THEN returns that failure`() = runTest {
        // Given
        prepareScenario(startError = IllegalArgumentException("boom"))

        // When
        val result = starter(LoginProvider.GOOGLE)

        // Then
        val error = result.exceptionOrNull()
        assertIs<IllegalArgumentException>(error)
        assertEquals("boom", error.message)
    }

    @Test
    fun `GIVEN a flow that is cancelled WHEN starting THEN rethrows the cancellation`() = runTest {
        // Given
        prepareScenario(startError = CancellationException("cancelled"))

        // When
        val thrown = runCatching { starter(LoginProvider.GOOGLE) }.exceptionOrNull()

        // Then
        assertIs<CancellationException>(thrown)
    }

    private fun prepareScenario(
        isSheetComposed: Boolean = true,
        startError: Throwable? = null,
    ) {
        startedProviders = mutableListOf()
        nativeSignInFlows = NativeSignInFlows()
        registeredFlows = LoginProvider.entries.associateWith { provider ->
            {
                startError?.let { throw it }
                startedProviders += provider
            }
        }
        if (isSheetComposed) {
            nativeSignInFlows.register(registeredFlows)
        }
        starter = NativeSignInStarter(nativeSignInFlows = nativeSignInFlows)
    }
}
