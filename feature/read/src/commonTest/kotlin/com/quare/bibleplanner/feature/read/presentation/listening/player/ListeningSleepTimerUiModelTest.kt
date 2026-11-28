package com.quare.bibleplanner.feature.read.presentation.listening.player

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

internal class ListeningSleepTimerUiModelTest {
    @Test
    fun `GIVEN a timer without a countdown WHEN reading its remaining clock text THEN has none`() {
        // Given
        val timer = ListeningSleepTimerUiModel(
            selectedOption = ListeningSleepTimerOption.END_OF_CHAPTER,
            remaining = null,
        )

        // When
        val text = timer.remainingClockText

        // Then
        assertNull(text)
    }

    @Test
    fun `GIVEN a countdown with time left WHEN reading its remaining clock text THEN formats the time left`() {
        // Given
        val timer = ListeningSleepTimerUiModel(
            selectedOption = ListeningSleepTimerOption.FIFTEEN_MINUTES,
            remaining = 9.minutes + 5.seconds,
        )

        // When
        val text = timer.remainingClockText

        // Then
        assertEquals("9:05", text)
    }
}
