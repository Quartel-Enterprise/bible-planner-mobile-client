package com.quare.bibleplanner.feature.releasenotes.data.mapper

import com.quare.bibleplanner.core.utils.locale.Language
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ReleaseNotesLanguageMapperTest {
    private val mapper = ReleaseNotesLanguageMapper()

    @Test
    fun `GIVEN english WHEN mapping to the code THEN it is en`() {
        // Given
        val language = Language.ENGLISH

        // When
        val code = mapper.mapToCode(language)

        // Then
        assertEquals("en", code)
    }

    @Test
    fun `GIVEN brazilian portuguese WHEN mapping to the code THEN it is pt`() {
        // Given
        val language = Language.PORTUGUESE_BRAZIL

        // When
        val code = mapper.mapToCode(language)

        // Then
        assertEquals("pt", code)
    }

    @Test
    fun `GIVEN spanish WHEN mapping to the code THEN it is es`() {
        // Given
        val language = Language.SPANISH

        // When
        val code = mapper.mapToCode(language)

        // Then
        assertEquals("es", code)
    }
}
