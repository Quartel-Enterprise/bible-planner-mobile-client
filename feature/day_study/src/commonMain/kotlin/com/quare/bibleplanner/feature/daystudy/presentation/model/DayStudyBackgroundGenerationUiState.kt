package com.quare.bibleplanner.feature.daystudy.presentation.model

import com.quare.bibleplanner.core.daystudy.domain.model.DayStudyGenerationJob

data class DayStudyBackgroundGenerationUiState(
    val isVisible: Boolean,
    val jobs: List<DayStudyGenerationJob>,
)
