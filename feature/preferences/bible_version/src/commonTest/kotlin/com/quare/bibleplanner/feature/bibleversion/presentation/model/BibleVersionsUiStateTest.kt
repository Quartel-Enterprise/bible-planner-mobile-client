package com.quare.bibleplanner.feature.bibleversion.presentation.model

import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.bibleversion.fake.bibleModel
import kotlin.test.Test
import kotlin.test.assertEquals

internal class BibleVersionsUiStateTest {
    @Test
    fun `GIVEN versions grouped by language WHEN reading the languages THEN keeps the order they are listed in`() {
        // Given
        val state = BibleVersionsUiState.Success(
            mapOf(
                Language.SPANISH to listOf(
                    bibleModel(
                        id = "RVR",
                        language = Language.SPANISH,
                    ),
                ),
                Language.PORTUGUESE_BRAZIL to listOf(bibleModel(id = "ACF")),
                Language.ENGLISH to listOf(
                    bibleModel(
                        id = "KJV",
                        language = Language.ENGLISH,
                    ),
                ),
            ),
        )

        // When
        val languages = state.languages

        // Then
        assertEquals(
            expected = listOf(Language.SPANISH, Language.PORTUGUESE_BRAZIL, Language.ENGLISH),
            actual = languages,
        )
    }
}
