package com.quare.bibleplanner.feature.editprofile.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.EditNameNavRoute
import com.quare.bibleplanner.core.model.route.EditPhotoSourceNavRoute
import com.quare.bibleplanner.core.model.route.NavRoute
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.feature.editprofile.presentation.model.EditProfileUiAction
import com.quare.bibleplanner.feature.editprofile.presentation.model.EditProfileUiEvent
import com.quare.bibleplanner.ui.utils.presentation.TrackedViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch

class EditProfileViewModel internal constructor(
    private val navigator: Navigator,
    trackEvent: TrackEvent,
) : TrackedViewModel<EditProfileUiEvent>(trackEvent) {
    val uiAction: SharedFlow<EditProfileUiAction>
        field = MutableSharedFlow<EditProfileUiAction>()

    // Why: SwiftUI can't collect a Flow; it observes the screen through this, built only when it asks for it.
    val actionWatcher: FlowWatcher<EditProfileUiAction> by lazy { FlowWatcher(uiAction, viewModelScope) }

    // Why: a sheet can report one close twice (its close button and its dismiss request); it leaves once.
    private var hasClosed = false

    override fun handleEvent(event: EditProfileUiEvent) {
        when (event) {
            EditProfileUiEvent.OnChangeNameClick -> replaceWith(EditNameNavRoute)
            EditProfileUiEvent.OnChangeImageClick -> replaceWith(EditPhotoSourceNavRoute)
            EditProfileUiEvent.OnClose -> close()
        }
    }

    private fun close() {
        if (hasClosed) return
        hasClosed = true
        trackEvent(AnalyticsEventNames.EDIT_PROFILE_DISMISSED, emptyMap())
        navigator.navigateBack()
    }

    private fun replaceWith(route: NavRoute) {
        viewModelScope.launch { uiAction.emit(EditProfileUiAction(route)) }
    }
}
