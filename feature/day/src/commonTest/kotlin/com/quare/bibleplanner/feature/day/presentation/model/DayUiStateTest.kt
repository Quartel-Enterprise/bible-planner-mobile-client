package com.quare.bibleplanner.feature.day.presentation.model

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.day.domain.model.UpdateReadStatusOfPassageStrategy
import com.quare.bibleplanner.feature.day.fixture.chapterPassage
import com.quare.bibleplanner.feature.day.fixture.loadedDayUiState
import com.quare.bibleplanner.feature.day.fixture.wholeBookPassage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal class DayUiStateTest {
    @Test
    fun `GIVEN the first day of the first week WHEN reading the day index THEN it is 1`() {
        // Given
        val state = loadedDayUiState(
            weekNumber = 1,
            dayNumber = 1,
        )

        // When
        val dayIndex = state.dayIndex

        // Then
        assertEquals(1, dayIndex)
    }

    @Test
    fun `GIVEN the fifth day of the third week WHEN reading the day index THEN it is 19`() {
        // Given
        val state = loadedDayUiState(
            weekNumber = 3,
            dayNumber = 5,
        )

        // When
        val dayIndex = state.dayIndex

        // Then
        assertEquals(19, dayIndex)
    }

    @Test
    fun `GIVEN the last day of a week WHEN reading the day index THEN it counts every day of the earlier weeks`() {
        // Given
        val state = loadedDayUiState(
            weekNumber = 2,
            dayNumber = 7,
        )

        // When
        val dayIndex = state.dayIndex

        // Then
        assertEquals(14, dayIndex)
    }

    @Test
    fun `GIVEN a day with no passages WHEN reading the passage rows THEN there are none`() {
        // Given
        val state = loadedDayUiState(passages = emptyList())

        // When
        val rows = state.passageRows

        // Then
        assertTrue(rows.isEmpty())
    }

    @Test
    fun `GIVEN a whole book and a chapter passage WHEN reading the passage rows THEN maps them with the read status`() {
        // Given
        val obadiah = wholeBookPassage(
            bookId = BookId.OBA,
            isRead = true,
        )
        val genesis = chapterPassage(
            bookId = BookId.GEN,
            chapterNumbers = listOf(1, 2),
        )
        val state = loadedDayUiState(
            passages = listOf(obadiah, genesis),
            chapterReadStatus = mapOf((1 to 1) to true),
        )

        // When
        val rows = state.passageRows

        // Then
        assertEquals(listOf(obadiah, genesis, genesis), rows.map { it.passage })
        assertEquals(listOf(null, genesis.chapters[0], genesis.chapters[1]), rows.map { it.chapter })
        assertEquals(listOf(true, false, true), rows.map { it.isRead })
        assertEquals(
            listOf(
                UpdateReadStatusOfPassageStrategy.EntireBook(passageIndex = 0),
                UpdateReadStatusOfPassageStrategy.Chapter(
                    passageIndex = 1,
                    chapterIndex = 0,
                ),
                UpdateReadStatusOfPassageStrategy.Chapter(
                    passageIndex = 1,
                    chapterIndex = 1,
                ),
            ),
            rows.map { it.toggleStrategy },
        )
    }
}
