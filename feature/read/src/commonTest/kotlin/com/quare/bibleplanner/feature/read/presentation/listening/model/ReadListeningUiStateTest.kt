package com.quare.bibleplanner.feature.read.presentation.listening.model

import com.quare.bibleplanner.feature.read.fixture.availableListeningUiState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import com.quare.bibleplanner.feature.read.presentation.listening.getListeningMinutes as estimateListeningMinutes

internal class ReadListeningUiStateTest {
    private val verseTexts = List(30) { "word ".repeat(25) }

    @Test
    fun `GIVEN a state at double speed WHEN estimating the minutes THEN matches the shared estimate at that speed`() {
        // Given
        val state = availableListeningUiState().copy(speed = 2f)

        // When
        val minutes = state.getListeningMinutes(verseTexts)

        // Then
        assertEquals(
            estimateListeningMinutes(
                verseTexts = verseTexts,
                speed = 2f,
            ),
            minutes,
        )
    }

    @Test
    fun `GIVEN normal and double speed WHEN estimating the minutes THEN the faster one takes fewer`() {
        // Given
        val normal = availableListeningUiState().copy(speed = 1f)
        val faster = normal.copy(speed = 2f)

        // When
        val minutes = normal.getListeningMinutes(verseTexts) to faster.getListeningMinutes(verseTexts)

        // Then
        assertTrue(minutes.second < minutes.first)
    }
}
