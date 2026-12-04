package com.quare.bibleplanner.feature.logout.presentation.model

import com.quare.bibleplanner.feature.logout.domain.usecase.LogoutPhase

sealed interface LogoutUiState {
    data object Idle : LogoutUiState

    data class Loading(
        val phase: LogoutPhase,
    ) : LogoutUiState

    // Why: the flush fails on any synchronizer's error or on its timeout, so the UI can't name what is unsynced.
    data object PendingChangesError : LogoutUiState
}
