package com.quare.bibleplanner.feature.inappupdate.presentation.model

sealed interface InAppUpdateDownloadUiAction {
    data object ShowDownloadFailed : InAppUpdateDownloadUiAction
}
