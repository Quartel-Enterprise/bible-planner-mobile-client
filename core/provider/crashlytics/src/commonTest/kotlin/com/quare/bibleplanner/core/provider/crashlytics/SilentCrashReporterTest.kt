package com.quare.bibleplanner.core.provider.crashlytics

import kotlin.test.Test
import kotlin.test.assertTrue

internal class SilentCrashReporterTest {
    @Test
    fun `GIVEN the silent reporter WHEN turning collection on and off THEN nothing fails`() {
        // Given
        val reporter = SilentCrashReporter

        // When
        val result = runCatching {
            reporter.setCollectionEnabled(true)
            reporter.setCollectionEnabled(false)
        }

        // Then
        assertTrue(result.isSuccess)
    }

    @Test
    fun `GIVEN the silent reporter WHEN recording an exception THEN swallows it without failing`() {
        // Given
        val throwable = IllegalStateException("boom")

        // When
        val result = runCatching { SilentCrashReporter.recordException(throwable) }

        // Then
        assertTrue(result.isSuccess)
    }
}
