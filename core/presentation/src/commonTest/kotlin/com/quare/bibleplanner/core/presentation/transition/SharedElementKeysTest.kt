package com.quare.bibleplanner.core.presentation.transition

import kotlin.test.Test
import kotlin.test.assertEquals

internal class SharedElementKeysTest {
    @Test
    fun `GIVEN a book name WHEN building its key THEN prefixes it with title`() {
        // Given
        val bookName = "Genesis"

        // When
        val key = SharedElementKeys.buildBookNameKey(bookName)

        // Then
        assertEquals(
            expected = "title-Genesis",
            actual = key,
        )
    }

    @Test
    fun `GIVEN a book and a chapter WHEN building the read top bar key THEN holds both`() {
        // Given
        val bookName = "Genesis"

        // When
        val key = SharedElementKeys.buildReadTopBarBookChapterKey(
            bookName = bookName,
            chapterNumber = 3,
        )

        // Then
        assertEquals(
            expected = "read-top-bar-shared-transition-Genesis-3",
            actual = key,
        )
    }
}
