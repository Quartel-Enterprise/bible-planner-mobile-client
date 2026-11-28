package com.quare.bibleplanner.core.books.presentation.model

import bibleplanner.core.books.generated.resources.Res
import bibleplanner.core.books.generated.resources.gospels
import bibleplanner.core.books.generated.resources.new_testament
import bibleplanner.core.books.generated.resources.old_testament
import bibleplanner.core.books.generated.resources.pentateuch
import bibleplanner.core.books.generated.resources.revelation
import com.quare.bibleplanner.core.books.presentation.mapper.BookGroupMapper
import kotlinx.coroutines.test.runTest
import org.jetbrains.compose.resources.getString
import kotlin.test.Test
import kotlin.test.assertEquals

internal class BookTitlesTest {
    @Test
    fun `GIVEN the group resources WHEN getting the group titles THEN titles every group in order`() = runTest {
        // Given
        val expectedGroups = listOf(
            BookGroup.Pentateuch,
            BookGroup.HistoricalBooks,
            BookGroup.WisdomBooks,
            BookGroup.MajorProphets,
            BookGroup.MinorProphets,
            BookGroup.Gospels,
            BookGroup.Acts,
            BookGroup.PaulineEpistles,
            BookGroup.GeneralEpistles,
            BookGroup.Revelation,
        )
        val expectedTitles = mapOf(
            BookGroup.Pentateuch to getString(Res.string.pentateuch),
            BookGroup.Gospels to getString(Res.string.gospels),
            BookGroup.Revelation to getString(Res.string.revelation),
        )

        // When
        val groupTitles = getBookGroupTitles()

        // Then
        assertEquals(expectedGroups, groupTitles.keys.toList())
        assertEquals(expectedTitles, groupTitles.filterKeys { it in expectedTitles })
    }

    @Test
    fun `GIVEN the testament resources WHEN getting the testament titles THEN titles both testaments`() = runTest {
        // Given
        val expectedTitles = mapOf(
            BookTestament.OldTestament to getString(Res.string.old_testament),
            BookTestament.NewTestament to getString(Res.string.new_testament),
        )

        // When
        val testamentTitles = getBookTestamentTitles()

        // Then
        assertEquals(expectedTitles, testamentTitles)
    }

    @Test
    fun `GIVEN every group WHEN getting its key THEN each group has its own constant key`() {
        // Given
        val groups = BookGroupMapper().canonicalGroupOrder

        // When
        val keys = groups.map { it.key }

        // Then
        assertEquals(groups.size, keys.toSet().size)
        assertEquals("pentateuch", BookGroup.Pentateuch.key)
        assertEquals("pauline_epistles", BookGroup.PaulineEpistles.key)
    }
}
