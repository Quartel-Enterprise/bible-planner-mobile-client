package com.quare.bibleplanner.feature.deleteprogress.presentation.model

sealed interface DeleteAllProgressUiState {
    // Why: without an account there is no cloud copy and no account to keep, so the confirmation says so.
    data class Idle(
        val isSignedIn: Boolean,
    ) : DeleteAllProgressUiState

    data object Loading : DeleteAllProgressUiState

    data object Success : DeleteAllProgressUiState
}
