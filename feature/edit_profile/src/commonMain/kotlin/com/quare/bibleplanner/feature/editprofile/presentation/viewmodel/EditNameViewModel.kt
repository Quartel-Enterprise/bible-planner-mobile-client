package com.quare.bibleplanner.feature.editprofile.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.EditNameNavRoute
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.profile.domain.usecase.ObserveUserProfile
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.feature.editprofile.domain.usecase.UpdateDisplayName
import com.quare.bibleplanner.feature.editprofile.presentation.model.EditNameUiAction
import com.quare.bibleplanner.feature.editprofile.presentation.model.EditNameUiEvent
import com.quare.bibleplanner.feature.editprofile.presentation.model.EditNameUiState
import com.quare.bibleplanner.ui.utils.presentation.TrackedViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import software.quare.loadable.Loadable

class EditNameViewModel internal constructor(
    private val observeUserProfile: ObserveUserProfile,
    private val updateDisplayName: UpdateDisplayName,
    private val navigator: Navigator,
    trackEvent: TrackEvent,
) : TrackedViewModel<EditNameUiEvent>(trackEvent) {
    val uiAction: SharedFlow<EditNameUiAction>
        field = MutableSharedFlow<EditNameUiAction>()

    val uiState: StateFlow<EditNameUiState> = observeUserProfile()
        .map { profile ->
            EditNameUiState(currentName = Loadable.Loaded(profile?.displayName))
        }.onStart { emit(EditNameUiState(currentName = Loadable.Loading)) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = EditNameUiState(currentName = Loadable.Loading),
        )

    // Why: SwiftUI can't collect a Flow; it observes the screen through these, built only when it asks for them.
    val stateWatcher: FlowWatcher<EditNameUiState> by lazy { FlowWatcher(uiState, viewModelScope) }

    val actionWatcher: FlowWatcher<EditNameUiAction> by lazy { FlowWatcher(uiAction, viewModelScope) }

    /*
     * Why: saving and cancelling are exclusive exits. A cancel (a tap outside the dialog) while a save is in flight
     * would track a cancel and close the dialog, clearing this ViewModel and the save with it. The pop itself needs
     * no flag: navigateBackFrom only pops while the dialog is on top.
     */
    private var hasLeft = false

    override fun handleEvent(event: EditNameUiEvent) {
        if (hasLeft) return
        hasLeft = true
        when (event) {
            is EditNameUiEvent.OnSaveClick -> save(event.name)
            EditNameUiEvent.OnCancel -> cancel()
        }
    }

    private fun cancel() {
        trackEvent(
            name = AnalyticsEventNames.PROFILE_NAME_EDIT_CANCELLED,
            params = emptyMap(),
        )
        navigateBack()
    }

    private fun save(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            navigateBack()
            return
        }
        viewModelScope.launch {
            if (trimmed == observeUserProfile().first()?.displayName) {
                navigateBack()
                return@launch
            }
            updateDisplayName(trimmed)
            navigateBack()
            uiAction.emit(EditNameUiAction.NotifyNameUpdated)
        }
    }

    private fun navigateBack() {
        navigator.navigateBackFrom(EditNameNavRoute)
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
