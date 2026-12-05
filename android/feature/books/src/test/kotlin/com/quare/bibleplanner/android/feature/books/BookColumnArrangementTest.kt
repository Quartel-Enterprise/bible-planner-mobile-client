package com.quare.bibleplanner.android.feature.books

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.books.presentation.model.BookPresentationModel
import kotlin.test.Test
import kotlin.test.assertEquals

internal class BookColumnArrangementTest {
    @Test
    fun `GIVEN five books and two columns WHEN placing them THEN each row holds the next book of each column`() {
        // Given
        val books = createBooks(count = 5)

        // When
        val placements = createBookColumnPlacements(
            books = books,
            columnCount = 2,
        )

        // Then
        assertEquals(listOf(0, 3, 1, 4, 2), placements.map { it.readingIndex })
        assertEquals(listOf(0, 0, 1, 1, 2), placements.map { it.indexInColumn })
        assertEquals(listOf(3, 2, 3, 2, 3), placements.map { it.columnSize })
    }

    @Test
    fun `GIVEN four books and two columns WHEN placing them THEN both columns hold two books`() {
        // Given
        val books = createBooks(count = 4)

        // When
        val placements = createBookColumnPlacements(
            books = books,
            columnCount = 2,
        )

        // Then
        assertEquals(listOf(0, 2, 1, 3), placements.map { it.readingIndex })
        assertEquals(listOf(2, 2, 2, 2), placements.map { it.columnSize })
    }

    @Test
    fun `GIVEN one column WHEN placing the books THEN they keep their order in a single column`() {
        // Given
        val books = createBooks(count = 3)

        // When
        val placements = createBookColumnPlacements(
            books = books,
            columnCount = 1,
        )

        // Then
        assertEquals(books, placements.map { it.book })
        assertEquals(listOf(0, 1, 2), placements.map { it.indexInColumn })
        assertEquals(listOf(3, 3, 3), placements.map { it.columnSize })
    }

    @Test
    fun `GIVEN a single book and two columns WHEN placing it THEN it is alone in the first column`() {
        // Given
        val books = createBooks(count = 1)

        // When
        val placements = createBookColumnPlacements(
            books = books,
            columnCount = 2,
        )

        // Then
        assertEquals(listOf(1), placements.map { it.columnSize })
    }

    @Test
    fun `GIVEN no books WHEN placing them THEN there are no placements`() {
        // Given
        val books = createBooks(count = 0)

        // When
        val placements = createBookColumnPlacements(
            books = books,
            columnCount = 2,
        )

        // Then
        assertEquals(emptyList(), placements)
    }

    @Test
    fun `GIVEN seven books and three columns WHEN placing them THEN no column is more than one book shorter`() {
        // Given
        val books = createBooks(count = 7)

        // When
        val placements = createBookColumnPlacements(
            books = books,
            columnCount = 3,
        )

        // Then
        assertEquals(listOf(0, 3, 5, 1, 4, 6, 2), placements.map { it.readingIndex })
    }

    private fun createBooks(count: Int): List<BookPresentationModel> = BookId.entries.take(count).map { id ->
        BookPresentationModel(
            id = id,
            name = id.name,
            chapterProgressText = "0 / 1",
            progress = 0f,
            percentageText = "0%",
            isCompleted = false,
            isFavorite = false,
        )
    }
}
