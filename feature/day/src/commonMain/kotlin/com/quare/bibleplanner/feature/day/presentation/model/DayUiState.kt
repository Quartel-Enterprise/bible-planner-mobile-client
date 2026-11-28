package com.quare.bibleplanner.feature.day.presentation.model

import com.quare.bibleplanner.core.model.plan.DayModel
import com.quare.bibleplanner.core.model.route.DayNavRoute
import com.quare.bibleplanner.core.plan.domain.getGlobalDayIndex
import com.quare.bibleplanner.feature.day.presentation.mapper.toDayPassageRows

sealed interface DayUiState {
    data object Loading : DayUiState

    data class Loaded(
        val day: DayModel,
        val weekNumber: Int,
        val dayRoute: DayNavRoute,
        val datePickerUiState: DatePickerUiState,
        val formattedReadDate: DatePresentationModel?,
        val chapterReadStatus: Map<Pair<Int, Int>, Boolean>,
        val completedPassagesCount: Int,
        val totalPassagesCount: Int,
    ) : DayUiState {
        // Why: Swift doesn't see :core:plan, and a Map keyed by Pair reaches it with boxed keys; the state offers both.
        val dayIndex: Int get() = getGlobalDayIndex(
            weekNumber = weekNumber,
            dayNumber = day.number,
        )

        val passageRows: List<DayPassageRow> get() = day.passages.toDayPassageRows(chapterReadStatus)
    }
}
