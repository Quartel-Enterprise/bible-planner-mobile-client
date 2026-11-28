package com.quare.bibleplanner.feature.bibleversion.presentation

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.platform.domain.usecase.RequestDownloadNotificationPermissionUseCase
import com.quare.bibleplanner.feature.bibleversion.domain.usecase.DismissBibleUpdatePromptUseCase
import com.quare.bibleplanner.feature.bibleversion.domain.usecase.GetPendingBibleUpdatesUseCase
import com.quare.bibleplanner.feature.bibleversion.domain.usecase.UpdateBibleVersionUseCase
import com.quare.bibleplanner.feature.bibleversion.presentation.model.PendingBibleUpdateItem
import com.quare.bibleplanner.feature.bibleversion.presentation.model.PendingBibleUpdatesUiEvent
import com.quare.bibleplanner.ui.utils.presentation.TrackedViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PendingBibleUpdatesViewModel internal constructor(
    private val updateBibleVersion: UpdateBibleVersionUseCase,
    private val dismissBibleUpdatePrompt: DismissBibleUpdatePromptUseCase,
    private val requestDownloadNotificationPermission: RequestDownloadNotificationPermissionUseCase,
    private val navigator: Navigator,
    getPendingBibleUpdates: GetPendingBibleUpdatesUseCase,
    trackEvent: TrackEvent,
) : TrackedViewModel<PendingBibleUpdatesUiEvent>(trackEvent) {
    // Why: null until the updates load, so a UI tells loading apart from a list that came back empty.
    val pendingUpdates: StateFlow<List<PendingBibleUpdateItem>?>
        field = MutableStateFlow<List<PendingBibleUpdateItem>?>(null)

    // Why: SwiftUI can't collect a Flow; it observes the screen through this, built only when it asks for it.
    val pendingUpdatesWatcher: FlowWatcher<List<PendingBibleUpdateItem>> by lazy {
        FlowWatcher(pendingUpdates.filterNotNull(), viewModelScope)
    }

    // Why: updating can outlast any UI tap guard, and a second run would download again and close twice.
    private var updateJob: Job? = null

    init {
        viewModelScope.launch {
            val items = getPendingBibleUpdates().map { bible ->
                PendingBibleUpdateItem(
                    id = bible.version.id,
                    name = bible.version.name,
                    size = bible.version.size,
                    isSelected = true,
                )
            }
            pendingUpdates.value = items
            // Why: the updates went away since the prompt was opened, and an empty prompt would have nothing to offer.
            if (items.isEmpty()) {
                navigator.navigateBack()
            }
        }
    }

    override fun handleEvent(event: PendingBibleUpdatesUiEvent) {
        when (event) {
            is PendingBibleUpdatesUiEvent.OnToggleVersion -> toggleVersion(event.id)
            PendingBibleUpdatesUiEvent.OnUpdateClick -> updateSelectedVersions()
            PendingBibleUpdatesUiEvent.OnDismissClick -> dismiss()
        }
    }

    private fun toggleVersion(id: String) {
        pendingUpdates.update { items ->
            items?.map { item ->
                if (item.id == id) item.copy(isSelected = !item.isSelected) else item
            }
        }
        val isSelected = pendingUpdates.value?.firstOrNull { it.id == id }?.isSelected ?: return
        trackEvent(
            name = AnalyticsEventNames.BIBLE_VERSION_UPDATE_PROMPT_VERSION_TOGGLED,
            params = mapOf(
                AnalyticsParams.VERSION_ID to id,
                AnalyticsParams.IS_SELECTED to isSelected,
            ),
        )
    }

    private fun updateSelectedVersions() {
        if (updateJob?.isActive == true) return
        updateJob = viewModelScope.launch {
            val selectedUpdates = pendingUpdates.value.orEmpty().filter { it.isSelected }
            selectedUpdates.forEach { item ->
                updateBibleVersion(item.id)
            }
            if (selectedUpdates.isNotEmpty()) {
                requestDownloadNotificationPermission()
            }
            navigator.navigateBack()
        }
    }

    private fun dismiss() {
        viewModelScope.launch {
            dismissBibleUpdatePrompt()
            navigator.navigateBack()
        }
    }
}
