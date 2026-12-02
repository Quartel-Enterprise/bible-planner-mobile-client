package com.quare.bibleplanner.feature.inappupdate.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.inappupdate.domain.model.UpdateDownloadState
import com.quare.bibleplanner.core.inappupdate.domain.usecase.InstallDownloadedUpdate
import com.quare.bibleplanner.core.inappupdate.domain.usecase.ObserveUpdateDownloadState
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.feature.inappupdate.presentation.model.InAppUpdateDownloadUiAction
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

class InAppUpdateDownloadViewModel internal constructor(
    private val installDownloadedUpdate: InstallDownloadedUpdate,
    private val trackEvent: TrackEvent,
    observeUpdateDownloadState: ObserveUpdateDownloadState,
) : ViewModel() {
    val uiAction: SharedFlow<InAppUpdateDownloadUiAction>
        field = MutableSharedFlow<InAppUpdateDownloadUiAction>()

    val downloadProgress: StateFlow<Int?>
        field = MutableStateFlow<Int?>(null)

    init {
        observeUpdateDownloadState()
            .onEach(::onDownloadState)
            .launchIn(viewModelScope)
    }

    private suspend fun onDownloadState(state: UpdateDownloadState) {
        when (state) {
            is UpdateDownloadState.Downloading -> downloadProgress.value = state.progress

            UpdateDownloadState.Downloaded -> {
                /*
                 * Why: the updater's StateFlow replays Downloaded to a ViewModel created after the download ended
                 * (activity recreated, process kept). That case is left to the foreground check, which owns
                 * installing an update downloaded earlier, so the same download isn't installed twice.
                 */
                val hasWatchedDownload = downloadProgress.value != null
                downloadProgress.value = null
                if (hasWatchedDownload) installDownloadedUpdate()
            }

            UpdateDownloadState.Failed -> {
                downloadProgress.value = null
                trackEvent(AnalyticsEventNames.UPDATE_DOWNLOAD_FAILED, emptyMap())
                uiAction.emit(InAppUpdateDownloadUiAction.ShowDownloadFailed)
            }

            UpdateDownloadState.Idle -> downloadProgress.value = null
        }
    }
}
