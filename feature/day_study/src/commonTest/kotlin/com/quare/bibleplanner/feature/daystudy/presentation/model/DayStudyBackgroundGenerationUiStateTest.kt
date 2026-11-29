package com.quare.bibleplanner.feature.daystudy.presentation.model

import com.quare.bibleplanner.core.daystudy.domain.model.DayStudyGenerationJob
import com.quare.bibleplanner.core.daystudy.domain.model.DayStudyGenerationStatus
import com.quare.bibleplanner.core.daystudy.domain.model.DayStudyPhaseModel
import com.quare.bibleplanner.core.model.route.DayNavRoute
import kotlin.test.Test
import kotlin.test.assertEquals

class DayStudyBackgroundGenerationUiStateTest {
    private val state = DayStudyBackgroundGenerationUiState(
        isVisible = true,
        jobs = emptyList(),
    )

    @Test
    fun `GIVEN a job in the context phase WHEN reading its phase index THEN gets the context generation phase`() {
        // Given
        val job = job(phase = DayStudyPhaseModel.CONTEXT)

        // When
        val index = state.phaseIndexOf(job)

        // Then
        assertEquals(
            expected = DayStudyGenerationPhase.CONTEXT.ordinal,
            actual = index,
        )
    }

    @Test
    fun `GIVEN a job before its first phase WHEN reading its phase index THEN gets the reading phase`() {
        // Given
        val job = job(phase = null)

        // When
        val index = state.phaseIndexOf(job)

        // Then
        assertEquals(
            expected = DayStudyGenerationPhase.READING.ordinal,
            actual = index,
        )
    }

    private fun job(phase: DayStudyPhaseModel?): DayStudyGenerationJob = DayStudyGenerationJob(
        key = "ONE_YEAR|1|1",
        label = "Gênesis 1",
        dayRoute = DayNavRoute(
            dayNumber = 1,
            weekNumber = 1,
            readingPlanType = "ONE_YEAR",
        ),
        phase = phase,
        status = DayStudyGenerationStatus.Generating,
    )
}
