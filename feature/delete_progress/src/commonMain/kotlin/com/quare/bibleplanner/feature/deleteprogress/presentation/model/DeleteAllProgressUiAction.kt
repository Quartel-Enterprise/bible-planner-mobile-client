package com.quare.bibleplanner.feature.deleteprogress.presentation.model

sealed interface DeleteAllProgressUiAction {
    // Why: a reset that fails within one frame goes Idle -> Loading -> Idle, which a StateFlow may never report.
    data object ShowError : DeleteAllProgressUiAction
}
