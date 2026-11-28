package com.quare.bibleplanner.feature.read.presentation.listening.model

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningWordTargetModel
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ListeningWordSpanUiModelTest {
    @Test
    fun `GIVEN the book of the chapter being spoken WHEN mapping it to a span THEN targets the book without offsets`() {
        // Given
        val target = ListeningWordTargetModel.ChapterBook

        // When
        val span = target.toSpan()

        // Then
        assertEquals(
            ListeningWordSpanUiModel(
                target = ListeningWordTarget.CHAPTER_BOOK,
                start = 0,
                endExclusive = 0,
            ),
            span,
        )
    }

    @Test
    fun `GIVEN the chapter number being spoken WHEN mapping it to a span THEN targets the number without offsets`() {
        // Given
        val target = ListeningWordTargetModel.ChapterNumber

        // When
        val span = target.toSpan()

        // Then
        assertEquals(
            ListeningWordSpanUiModel(
                target = ListeningWordTarget.CHAPTER_NUMBER,
                start = 0,
                endExclusive = 0,
            ),
            span,
        )
    }

    @Test
    fun `GIVEN a heading word being spoken WHEN mapping it to a span THEN targets the heading past its last char`() {
        // Given
        val target = ListeningWordTargetModel.Heading(3..8)

        // When
        val span = target.toSpan()

        // Then
        assertEquals(
            ListeningWordSpanUiModel(
                target = ListeningWordTarget.HEADING,
                start = 3,
                endExclusive = 9,
            ),
            span,
        )
    }

    @Test
    fun `GIVEN a verse word being spoken WHEN mapping it to a span THEN targets the verse past its last char`() {
        // Given
        val target = ListeningWordTargetModel.Verse(0..2)

        // When
        val span = target.toSpan()

        // Then
        assertEquals(
            ListeningWordSpanUiModel(
                target = ListeningWordTarget.VERSE,
                start = 0,
                endExclusive = 3,
            ),
            span,
        )
    }
}
