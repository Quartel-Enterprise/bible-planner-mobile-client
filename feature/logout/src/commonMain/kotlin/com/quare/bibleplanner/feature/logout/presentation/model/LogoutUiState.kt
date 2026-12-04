package com.quare.bibleplanner.feature.logout.presentation.model

import com.quare.bibleplanner.feature.logout.domain.usecase.LogoutPhase

sealed interface LogoutUiState {
    data object Idle : LogoutUiState

    data class Loading(
        val phase: LogoutPhase,
    ) : LogoutUiState

    // Why: the flush pushes every synchronizer and stops at the first failure, so the UI can't name what stayed unsynced.
    data object PendingChangesError : LogoutUiState
}
