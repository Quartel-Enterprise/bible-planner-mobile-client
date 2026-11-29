package com.quare.bibleplanner.feature.deleteversion.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.books.domain.BibleVersionDownloaderFacade
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.DeleteVersionNavRoute
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.utils.suspendRunCatching
import com.quare.bibleplanner.feature.deleteversion.presentation.model.DeleteVersionUiEvent
import com.quare.bibleplanner.feature.deleteversion.presentation.model.DeleteVersionUiState
import com.quare.bibleplanner.ui.utils.presentation.TrackedViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DeleteVersionViewModel internal constructor(
    private val bibleVersionDownloaderFacade: BibleVersionDownloaderFacade,
    private val navigator: Navigator,
    private val route: DeleteVersionNavRoute,
    trackEvent: TrackEvent,
) : TrackedViewModel<DeleteVersionUiEvent>(trackEvent) {
    val uiState: StateFlow<DeleteVersionUiState>
        field = MutableStateFlow<DeleteVersionUiState>(DeleteVersionUiState.Idle)

    // Why: SwiftUI and the web can't collect a Flow; they observe the dialog through this, built only when asked for.
    val stateWatcher: FlowWatcher<DeleteVersionUiState> by lazy { FlowWatcher(uiState, viewModelScope) }

    private val versionId = route.versionId

    override fun handleEvent(event: DeleteVersionUiEvent) {
        when (event) {
            DeleteVersionUiEvent.OnConfirmDelete -> confirmDelete()
            DeleteVersionUiEvent.OnCancel -> dismiss()
        }
    }

    private fun confirmDelete() {
        // Why: a second confirm while deleting would delete again and pop the screen below on its second dismiss.
        if (uiState.value == DeleteVersionUiState.Loading) return
        uiState.update { DeleteVersionUiState.Loading }
        viewModelScope.launch {
            suspendRunCatching { bibleVersionDownloaderFacade.deleteDownload(versionId) }
                .onSuccess {
                    trackEvent(
                        name = AnalyticsEventNames.BIBLE_VERSION_DELETED,
                        params = mapOf(AnalyticsParams.VERSION_ID to versionId),
                    )
                    dismiss()
                }.onFailure {
                    uiState.update { DeleteVersionUiState.Idle }
                }
        }
    }

    // Why: a cancel that lands while a deletion closes the dialog must not pop the Bible version sheet below it.
    private fun dismiss() {
        viewModelScope.launch {
            navigator.navigateBackFrom(route)
        }
    }
}
