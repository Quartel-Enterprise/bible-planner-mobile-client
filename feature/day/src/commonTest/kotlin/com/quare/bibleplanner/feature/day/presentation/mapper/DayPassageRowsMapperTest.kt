package com.quare.bibleplanner.feature.day.presentation.mapper

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.feature.day.domain.model.ChapterClickStrategy
import com.quare.bibleplanner.feature.day.domain.model.UpdateReadStatusOfPassageStrategy
import com.quare.bibleplanner.feature.day.fixture.chapterPassage
import com.quare.bibleplanner.feature.day.fixture.wholeBookPassage
import com.quare.bibleplanner.feature.day.presentation.model.DayPassageRow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal class DayPassageRowsMapperTest {
    @Test
    fun `GIVEN no passages WHEN mapping THEN returns no rows`() {
        // Given
        val passages = emptyList<PassageModel>()

        // When
        val rows = passages.toDayPassageRows(chapterReadStatus = emptyMap())

        // Then
        assertTrue(rows.isEmpty())
    }

    @Test
    fun `GIVEN an unread whole book passage WHEN mapping THEN returns one unread row for the entire book`() {
        // Given
        val passage = wholeBookPassage(
            bookId = BookId.OBA,
            isRead = false,
        )

        // When
        val rows = listOf(passage).toDayPassageRows(chapterReadStatus = emptyMap())

        // Then
        assertEquals(
            listOf(
                DayPassageRow(
                    passage = passage,
                    chapter = null,
                    isRead = false,
                    clickStrategy = ChapterClickStrategy.NavigateToFirstChapterOfTheBook(
                        bookId = BookId.OBA,
                        isChapterRead = false,
                    ),
                    toggleStrategy = UpdateReadStatusOfPassageStrategy.EntireBook(passageIndex = 0),
                ),
            ),
            rows,
        )
    }

    @Test
    fun `GIVEN a read whole book passage WHEN mapping THEN returns one read row whose click strategy is read`() {
        // Given
        val passage = wholeBookPassage(
            bookId = BookId.JUD,
            isRead = true,
        )

        // When
        val rows = listOf(passage).toDayPassageRows(chapterReadStatus = emptyMap())

        // Then
        val row = rows.single()
        assertEquals(true, row.isRead)
        assertEquals(
            ChapterClickStrategy.NavigateToFirstChapterOfTheBook(
                bookId = BookId.JUD,
                isChapterRead = true,
            ),
            row.clickStrategy,
        )
    }

    @Test
    fun `GIVEN a passage with chapters WHEN mapping THEN returns one row per chapter in chapter order`() {
        // Given
        val passage = chapterPassage(
            bookId = BookId.EXO,
            chapterNumbers = listOf(20, 21, 22),
        )

        // When
        val rows = listOf(passage).toDayPassageRows(chapterReadStatus = emptyMap())

        // Then
        assertEquals(passage.chapters, rows.map { it.chapter })
        assertTrue(rows.all { it.passage == passage })
    }

    @Test
    fun `GIVEN chapters past chapter one WHEN mapping THEN navigates by chapter number and toggles by position`() {
        // Given
        val passage = chapterPassage(
            bookId = BookId.EXO,
            chapterNumbers = listOf(20, 21),
            isRead = false,
        )

        // When
        val rows = listOf(passage).toDayPassageRows(chapterReadStatus = emptyMap())

        // Then
        assertEquals(
            listOf(
                ChapterClickStrategy.NavigateToChapter(
                    bookId = BookId.EXO,
                    isChapterRead = false,
                    chapterNumber = 20,
                ),
                ChapterClickStrategy.NavigateToChapter(
                    bookId = BookId.EXO,
                    isChapterRead = false,
                    chapterNumber = 21,
                ),
            ),
            rows.map { it.clickStrategy },
        )
        assertEquals(
            listOf(
                UpdateReadStatusOfPassageStrategy.Chapter(
                    passageIndex = 0,
                    chapterIndex = 0,
                ),
                UpdateReadStatusOfPassageStrategy.Chapter(
                    passageIndex = 0,
                    chapterIndex = 1,
                ),
            ),
            rows.map { it.toggleStrategy },
        )
    }

    @Test
    fun `GIVEN chapters marked read true false and missing WHEN mapping THEN only the chapter marked true is read`() {
        // Given
        val passage = chapterPassage(
            bookId = BookId.LEV,
            chapterNumbers = listOf(1, 2, 3),
        )
        val chapterReadStatus = mapOf(
            (0 to 0) to false,
            (0 to 1) to true,
        )

        // When
        val rows = listOf(passage).toDayPassageRows(chapterReadStatus)

        // Then
        assertEquals(listOf(false, true, false), rows.map { it.isRead })
    }

    @Test
    fun `GIVEN a read passage whose chapters have no read status WHEN mapping THEN its chapter rows are unread`() {
        // Given
        val passage = chapterPassage(
            bookId = BookId.RUT,
            chapterNumbers = listOf(1, 2),
            isRead = true,
        )

        // When
        val rows = listOf(passage).toDayPassageRows(chapterReadStatus = emptyMap())

        // Then
        assertEquals(listOf(false, false), rows.map { it.isRead })
    }

    @Test
    fun `GIVEN a read passage WHEN mapping its chapters THEN the click strategies carry the passage read status`() {
        // Given
        val passage = chapterPassage(
            bookId = BookId.RUT,
            chapterNumbers = listOf(4),
            isRead = true,
        )

        // When
        val rows = listOf(passage).toDayPassageRows(chapterReadStatus = emptyMap())

        // Then
        assertEquals(
            ChapterClickStrategy.NavigateToChapter(
                bookId = BookId.RUT,
                isChapterRead = true,
                chapterNumber = 4,
            ),
            rows.single().clickStrategy,
        )
    }

    @Test
    fun `GIVEN mixed chapter and whole book passages WHEN mapping THEN rows keep passage order and positions`() {
        // Given
        val matthew = chapterPassage(
            bookId = BookId.MAT,
            chapterNumbers = listOf(5, 6),
        )
        val philemon = wholeBookPassage(
            bookId = BookId.PHM,
            isRead = true,
        )
        val jude = wholeBookPassage(
            bookId = BookId.JUD,
            isRead = false,
        )
        val exodus = chapterPassage(
            bookId = BookId.EXO,
            chapterNumbers = listOf(12, 13),
        )

        // When
        val rows = listOf(matthew, philemon, jude, exodus).toDayPassageRows(chapterReadStatus = emptyMap())

        // Then
        assertEquals(
            listOf(matthew, matthew, philemon, jude, exodus, exodus),
            rows.map { it.passage },
        )
        assertEquals(
            listOf(
                UpdateReadStatusOfPassageStrategy.Chapter(
                    passageIndex = 0,
                    chapterIndex = 0,
                ),
                UpdateReadStatusOfPassageStrategy.Chapter(
                    passageIndex = 0,
                    chapterIndex = 1,
                ),
                UpdateReadStatusOfPassageStrategy.EntireBook(passageIndex = 1),
                UpdateReadStatusOfPassageStrategy.EntireBook(passageIndex = 2),
                UpdateReadStatusOfPassageStrategy.Chapter(
                    passageIndex = 3,
                    chapterIndex = 0,
                ),
                UpdateReadStatusOfPassageStrategy.Chapter(
                    passageIndex = 3,
                    chapterIndex = 1,
                ),
            ),
            rows.map { it.toggleStrategy },
        )
    }

    @Test
    fun `GIVEN read statuses keyed by a later passage WHEN mapping THEN they mark the chapters of that passage only`() {
        // Given
        val genesis = chapterPassage(
            bookId = BookId.GEN,
            chapterNumbers = listOf(1, 2),
        )
        val obadiah = wholeBookPassage(bookId = BookId.OBA)
        val exodus = chapterPassage(
            bookId = BookId.EXO,
            chapterNumbers = listOf(1, 2),
        )
        val chapterReadStatus = mapOf(
            (2 to 1) to true,
        )

        // When
        val rows = listOf(genesis, obadiah, exodus).toDayPassageRows(chapterReadStatus)

        // Then
        assertEquals(listOf(false, false, false, false, true), rows.map { it.isRead })
    }
}
