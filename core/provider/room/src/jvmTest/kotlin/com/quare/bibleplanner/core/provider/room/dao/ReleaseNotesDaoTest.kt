package com.quare.bibleplanner.core.provider.room.dao

import com.quare.bibleplanner.core.provider.room.createInMemoryDatabase
import com.quare.bibleplanner.core.provider.room.db.AppDatabase
import com.quare.bibleplanner.core.provider.room.entity.ReleaseNotesNoteEntity
import com.quare.bibleplanner.core.provider.room.entity.ReleaseNotesReleaseEntity
import com.quare.bibleplanner.core.provider.room.relation.ReleaseNotesReleaseWithNotes
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ReleaseNotesDaoTest {
    private lateinit var database: AppDatabase
    private lateinit var dao: ReleaseNotesDao

    @BeforeTest
    fun setUp() {
        database = createInMemoryDatabase()
        dao = database.releaseNotesDao()
    }

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun `GIVEN the releases of a language WHEN replacing them THEN reads only the new ones back in their order`() =
        runTest {
            // Given
            dao.replaceReleases(
                language = ENGLISH,
                releases = listOf(
                    createRelease(
                        version = "1.0.0",
                        position = 0,
                        notes = listOf("Old note"),
                    ),
                ),
            )

            // When
            dao.replaceReleases(
                language = ENGLISH,
                releases = listOf(
                    createRelease(
                        version = "2.0.0",
                        position = 0,
                        notes = listOf("First", "Second"),
                    ),
                    createRelease(
                        version = "1.0.0",
                        position = 1,
                        notes = listOf("Reworded note"),
                    ),
                ),
            )

            // Then
            assertEquals(
                expected = listOf(
                    "2.0.0" to listOf("First", "Second"),
                    "1.0.0" to listOf("Reworded note"),
                ),
                actual = readReleases(ENGLISH),
            )
        }

    @Test
    fun `GIVEN the releases of two languages WHEN replacing those of one THEN keeps the other ones`() = runTest {
        // Given
        dao.replaceReleases(
            language = PORTUGUESE,
            releases = listOf(
                createRelease(
                    version = "1.0.0",
                    position = 0,
                    notes = listOf("Nota"),
                ),
            ),
        )
        dao.replaceReleases(
            language = ENGLISH,
            releases = listOf(
                createRelease(
                    version = "1.0.0",
                    position = 0,
                    notes = listOf("Note"),
                ),
            ),
        )

        // When
        dao.replaceReleases(
            language = ENGLISH,
            releases = emptyList(),
        )

        // Then
        assertEquals(
            expected = listOf("1.0.0" to listOf("Nota")),
            actual = readReleases(PORTUGUESE),
        )
        assertEquals(
            expected = emptyList(),
            actual = readReleases(ENGLISH),
        )
    }

    private suspend fun readReleases(language: String): List<Pair<String, List<String>>> = dao
        .observeReleases(language)
        .first()
        .map { content ->
            content.release.version to content.notes
                .sortedBy(ReleaseNotesNoteEntity::position)
                .map(ReleaseNotesNoteEntity::text)
        }

    private fun createRelease(
        version: String,
        position: Int,
        notes: List<String>,
    ): ReleaseNotesReleaseWithNotes = ReleaseNotesReleaseWithNotes(
        release = ReleaseNotesReleaseEntity(
            id = 0,
            language = "ignored",
            position = position,
            version = version,
            isBeta = false,
            date = "2026-12-01",
        ),
        notes = notes.mapIndexed { notePosition, text ->
            ReleaseNotesNoteEntity(
                id = 0,
                releaseId = 0,
                position = notePosition,
                text = text,
            )
        },
    )

    private companion object {
        const val ENGLISH = "en"
        const val PORTUGUESE = "pt"
    }
}
