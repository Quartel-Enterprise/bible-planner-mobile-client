package com.quare.bibleplanner.feature.read.presentation.model

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.read.domain.model.ReadNavigationSuggestionsModel
import software.quare.loadable.Loadable
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class ReadHeaderUiModelTest {
    @Test
    fun `GIVEN a loaded version abbreviation WHEN reading the loaded value THEN it is the abbreviation`() {
        // Given
        val header = header(versionAbbreviation = Loadable.Loaded("NVI"))

        // When
        val abbreviation = header.loadedVersionAbbreviation

        // Then
        assertEquals(
            expected = "NVI",
            actual = abbreviation,
        )
    }

    @Test
    fun `GIVEN a version abbreviation still loading WHEN reading the loaded value THEN there is none`() {
        // Given
        val header = header(versionAbbreviation = Loadable.Loading)

        // When
        val abbreviation = header.loadedVersionAbbreviation

        // Then
        assertNull(abbreviation)
    }

    private fun header(versionAbbreviation: Loadable<String>): ReadHeaderUiModel = ReadHeaderUiModel(
        bookId = BookId.GEN,
        chapterNumber = 1,
        isChapterRead = false,
        navigationSuggestions = ReadNavigationSuggestionsModel(
            previous = null,
            next = null,
        ),
        versionAbbreviation = versionAbbreviation,
    )
}
