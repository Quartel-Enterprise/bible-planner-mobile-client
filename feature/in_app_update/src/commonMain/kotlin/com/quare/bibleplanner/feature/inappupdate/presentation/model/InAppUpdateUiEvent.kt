package com.quare.bibleplanner.feature.inappupdate.presentation.model

import com.quare.bibleplanner.core.presentation.UiEvent
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics

sealed interface InAppUpdateUiEvent : UiEvent {
    data object OnUpdateClick : InAppUpdateUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.UPDATE_ACCEPTED,
        )
    }

    data object OnDismiss : InAppUpdateUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.UPDATE_DISMISSED,
        )
    }
}
