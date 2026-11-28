package com.quare.bibleplanner.feature.editplanstartdate.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.date.ConvertUtcDateToLocalDateUseCase
import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.date.GetFinalTimestampAfterEditionUseCase
import com.quare.bibleplanner.core.date.LocalDateTimeProvider
import com.quare.bibleplanner.core.date.toLocalDate
import com.quare.bibleplanner.core.date.toTimestampUTC
import com.quare.bibleplanner.core.loginnudge.domain.usecase.RequestLoginNudgeIfNeeded
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.plan.domain.repository.PlanRepository
import com.quare.bibleplanner.core.plan.domain.usecase.SetPlanStartTimeUseCase
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.feature.editplanstartdate.presentation.model.EditPlanStartDateUiEvent
import com.quare.bibleplanner.feature.editplanstartdate.presentation.model.EditPlanStartDateUiState
import com.quare.bibleplanner.ui.utils.observe
import com.quare.bibleplanner.ui.utils.presentation.TrackedViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class EditPlanStartDateViewModel internal constructor(
    private val planRepository: PlanRepository,
    private val setPlanStartTime: SetPlanStartTimeUseCase,
    private val getFinalTimestampAfterEdition: GetFinalTimestampAfterEditionUseCase,
    private val convertUtcDateToLocalDate: ConvertUtcDateToLocalDateUseCase,
    private val currentTimestampProvider: CurrentTimestampProvider,
    private val localDateTimeProvider: LocalDateTimeProvider,
    private val requestLoginNudgeIfNeeded: RequestLoginNudgeIfNeeded,
    private val navigator: Navigator,
    trackEvent: TrackEvent,
) : TrackedViewModel<EditPlanStartDateUiEvent>(trackEvent) {
    val uiState: StateFlow<EditPlanStartDateUiState>
        field = MutableStateFlow<EditPlanStartDateUiState>(EditPlanStartDateUiState.Loading)

    // Why: SwiftUI and the web can't collect a Flow; they observe the screen through this, built only when asked for.
    val stateWatcher: FlowWatcher<EditPlanStartDateUiState> by lazy { FlowWatcher(uiState, viewModelScope) }

    init {
        loadInitialState()
    }

    private fun loadInitialState() {
        observe(planRepository.getStartPlanTimestamp()) { startDate ->
            val initialTimestamp = startDate?.toTimestampUTC() ?: localDateTimeProvider
                .getLocalDateTime(
                    currentTimestampProvider.getCurrentTimestamp(),
                ).toLocalDate()
                .toTimestampUTC()
            uiState.update {
                EditPlanStartDateUiState.Loaded(
                    initialTimestamp = initialTimestamp,
                )
            }
        }
    }

    override fun handleEvent(event: EditPlanStartDateUiEvent) {
        when (event) {
            is EditPlanStartDateUiEvent.OnDismissDialog -> dismissDialog()
            is EditPlanStartDateUiEvent.OnDateSelected -> onDateSelected(event.utcDateMillis)
        }
    }

    private fun dismissDialog() {
        viewModelScope.launch {
            navigator.navigateBack()
        }
    }

    private fun onDateSelected(utcDateMillis: Long) {
        viewModelScope.launch {
            setPlanStartTime(
                strategy = SetPlanStartTimeUseCase.Strategy.SpecificTime(
                    timestamp = getFinalTimestampAfterEdition(convertUtcDateToLocalDate(utcDateMillis)),
                ),
            )
            dismissDialog()
            requestLoginNudgeIfNeeded()
        }
    }
}
