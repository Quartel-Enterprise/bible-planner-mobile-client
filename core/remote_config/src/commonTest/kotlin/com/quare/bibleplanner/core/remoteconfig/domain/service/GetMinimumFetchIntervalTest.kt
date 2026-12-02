package com.quare.bibleplanner.core.remoteconfig.domain.service

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

internal class GetMinimumFetchIntervalTest {
    @Test
    fun `GIVEN a debug build WHEN getting the minimum fetch interval THEN fetches every time`() {
        // Given
        val isDebugBuild = true

        // When
        val interval = getMinimumFetchInterval(isDebugBuild = isDebugBuild)

        // Then
        assertEquals(Duration.ZERO, interval)
    }

    @Test
    fun `GIVEN a release build WHEN getting the minimum fetch interval THEN fetches at most every 15 minutes`() {
        // Given
        val isDebugBuild = false

        // When
        val interval = getMinimumFetchInterval(isDebugBuild = isDebugBuild)

        // Then
        assertEquals(15.minutes, interval)
    }
}
