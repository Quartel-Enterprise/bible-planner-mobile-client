package com.quare.bibleplanner.feature.releasenotes.domain.usecase.impl

import com.quare.bibleplanner.feature.releasenotes.domain.model.ReleaseNoteModel
import com.quare.bibleplanner.feature.releasenotes.domain.repository.ReleaseNotesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ObserveReleaseNotesUseCaseTest {
    private lateinit var useCase: ObserveReleaseNotesUseCase

    @Test
    fun `GIVEN notes in no particular order WHEN observing THEN sorts them from the newest version to the oldest`() =
        runTest {
            // Given
            prepareScenario(listOf(notesOf("2.9.0", "2.10.0", "1.0.0", "2.10.1", "10.0.0")))

            // When
            val emissions = useCase().toList()

            // Then
            assertEquals(
                listOf(listOf("10.0.0", "2.10.1", "2.10.0", "2.9.0", "1.0.0")),
                emissions.map { notes -> notes.map(ReleaseNoteModel::version) },
            )
        }

    @Test
    fun `GIVEN the notes change WHEN observing THEN sorts every list the repository gives`() = runTest {
        // Given
        prepareScenario(
            listOf(
                notesOf("1.0.0", "1.1.0"),
                notesOf("1.1.0", "1.2.0", "1.0.0"),
            ),
        )

        // When
        val emissions = useCase().toList()

        // Then
        assertEquals(
            listOf(
                listOf("1.1.0", "1.0.0"),
                listOf("1.2.0", "1.1.0", "1.0.0"),
            ),
            emissions.map { notes -> notes.map(ReleaseNoteModel::version) },
        )
    }

    @Test
    fun `GIVEN no notes WHEN observing THEN gives the empty list`() = runTest {
        // Given
        prepareScenario(listOf(emptyList()))

        // When
        val emissions = useCase().toList()

        // Then
        assertEquals(listOf(emptyList()), emissions)
    }

    @Test
    fun `GIVEN a version with four parts among the notes WHEN observing THEN still sorts the notes`() = runTest {
        // Given
        prepareScenario(listOf(notesOf("2.15.0", "2.15.0.1", "2.14.0")))

        // When
        val emissions = useCase().toList()

        // Then
        assertEquals(
            listOf(listOf("2.15.0.1", "2.15.0", "2.14.0")),
            emissions.map { notes -> notes.map(ReleaseNoteModel::version) },
        )
    }

    private fun notesOf(vararg versions: String): List<ReleaseNoteModel> = versions.map { version ->
        ReleaseNoteModel(
            version = version,
            changes = listOf("Change of $version"),
            dateRepresentation = null,
        )
    }

    private fun prepareScenario(emissions: List<List<ReleaseNoteModel>>) {
        useCase = ObserveReleaseNotesUseCase(
            releaseNotesRepository = object : ReleaseNotesRepository {
                override fun observeReleaseNotes(): Flow<List<ReleaseNoteModel>> = flowOf(*emissions.toTypedArray())

                override suspend fun refreshReleaseNotes(): Result<Unit> = error("unused")
            },
        )
    }
}
