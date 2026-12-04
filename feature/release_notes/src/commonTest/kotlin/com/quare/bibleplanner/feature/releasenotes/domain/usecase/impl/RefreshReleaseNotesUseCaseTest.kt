package com.quare.bibleplanner.feature.releasenotes.domain.usecase.impl

import com.quare.bibleplanner.feature.releasenotes.domain.model.ReleaseNoteModel
import com.quare.bibleplanner.feature.releasenotes.domain.repository.ReleaseNotesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

internal class RefreshReleaseNotesUseCaseTest {
    private lateinit var useCase: RefreshReleaseNotesUseCase

    @Test
    fun `GIVEN the repository refreshes the feed WHEN refreshing THEN succeeds`() = runTest {
        // Given
        prepareScenario(result = Result.success(Unit))

        // When
        val result = useCase()

        // Then
        assertEquals(Result.success(Unit), result)
    }

    @Test
    fun `GIVEN the repository fails to refresh the feed WHEN refreshing THEN gives the failure back`() = runTest {
        // Given
        prepareScenario(result = Result.failure(IllegalStateException("offline")))

        // When
        val result = useCase()

        // Then
        val error = assertIs<IllegalStateException>(result.exceptionOrNull())
        assertEquals("offline", error.message)
    }

    private fun prepareScenario(result: Result<Unit>) {
        useCase = RefreshReleaseNotesUseCase(
            releaseNotesRepository = object : ReleaseNotesRepository {
                override fun observeReleaseNotes(): Flow<List<ReleaseNoteModel>> = error("unused")

                override suspend fun refreshReleaseNotes(): Result<Unit> = result
            },
        )
    }
}
