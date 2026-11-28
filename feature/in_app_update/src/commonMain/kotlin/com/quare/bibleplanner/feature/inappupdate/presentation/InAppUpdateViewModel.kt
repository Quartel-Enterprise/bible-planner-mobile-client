package com.quare.bibleplanner.feature.inappupdate.presentation

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.inappupdate.domain.usecase.StartUpdate
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.InAppUpdateNavRoute
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.feature.inappupdate.presentation.model.InAppUpdateUiEvent
import com.quare.bibleplanner.feature.inappupdate.presentation.model.InAppUpdateUiState
import com.quare.bibleplanner.ui.utils.presentation.TrackedViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class InAppUpdateViewModel internal constructor(
    private val startUpdate: StartUpdate,
    private val navigator: Navigator,
    route: InAppUpdateNavRoute,
    trackEvent: TrackEvent,
) : TrackedViewModel<InAppUpdateUiEvent>(trackEvent) {
    private val source = route.source

    /*
     * Why: each action closes the prompt. A second tap while the update starts would navigate back
     * again and remove the screen under the prompt, or start the update twice.
     */
    private var hasHandledAction = false

    val uiState: StateFlow<InAppUpdateUiState>
        field = MutableStateFlow(InAppUpdateUiState(versionName = route.versionName))

    // Why: SwiftUI can't collect a Flow; it observes the sheet through this, built only when it asks for it.
    val stateWatcher: FlowWatcher<InAppUpdateUiState> by lazy { FlowWatcher(uiState, viewModelScope) }

    init {
        trackEvent(AnalyticsEventNames.UPDATE_PROMPT_SHOWN, getPromptParams(route.versionName))
    }

    override fun handleEvent(event: InAppUpdateUiEvent) {
        if (hasHandledAction) return
        hasHandledAction = true
        when (event) {
            InAppUpdateUiEvent.OnUpdateClick -> onUpdateClick()
            InAppUpdateUiEvent.OnDismiss -> onDismiss()
        }
    }

    private fun onUpdateClick() {
        trackEvent(AnalyticsEventNames.UPDATE_ACCEPTED, getSourceParams())
        viewModelScope.launch {
            startUpdate()
            navigator.navigateBack()
        }
    }

    private fun onDismiss() {
        trackEvent(AnalyticsEventNames.UPDATE_DISMISSED, getSourceParams())
        navigator.navigateBack()
    }

    private fun getPromptParams(versionName: String?): Map<String, Any> = buildMap {
        put(AnalyticsParams.SOURCE, source)
        versionName?.let { put(AnalyticsParams.VERSION, it) }
    }

    private fun getSourceParams(): Map<String, Any> = mapOf(AnalyticsParams.SOURCE to source)
}
