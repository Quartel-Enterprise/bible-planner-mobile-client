package com.quare.bibleplanner.feature.daystudy.presentation.model

import com.quare.bibleplanner.core.daystudy.domain.model.DayStudyGenerationJob

data class DayStudyBackgroundGenerationUiState(
    val isVisible: Boolean,
    val jobs: List<DayStudyGenerationJob>,
) {
    // Why: the phase a job is in, counted like DayStudyGenerationPhase; reading until its first phase arrives.
    fun phaseIndexOf(job: DayStudyGenerationJob): Int =
        job.phase?.toPhaseIndex() ?: DayStudyGenerationPhase.READING.ordinal
}
