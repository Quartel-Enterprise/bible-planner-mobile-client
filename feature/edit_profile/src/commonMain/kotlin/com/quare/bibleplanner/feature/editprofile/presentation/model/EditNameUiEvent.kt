package com.quare.bibleplanner.feature.editprofile.presentation.model

import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics
import com.quare.bibleplanner.ui.utils.presentation.UiEvent

sealed interface EditNameUiEvent : UiEvent {
    data class OnSaveClick(
        val name: String,
    ) : EditNameUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.PROFILE_NAME_UPDATED,
            params = emptyMap(),
        )
    }

    // Why: tracked in the ViewModel, only when the dialog leaves without saving.
    data object OnCancel : EditNameUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.PROFILE_NAME_EDIT_CANCELLED,
        )
    }
}
