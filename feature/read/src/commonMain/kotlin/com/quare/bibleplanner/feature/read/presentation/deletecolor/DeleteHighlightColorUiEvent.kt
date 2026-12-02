package com.quare.bibleplanner.feature.read.presentation.deletecolor

import com.quare.bibleplanner.core.presentation.UiEvent
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics

sealed interface DeleteHighlightColorUiEvent : UiEvent {
    data class OnConfirmClick(
        val shouldKeepHighlights: Boolean,
    ) : DeleteHighlightColorUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.HIGHLIGHT_CUSTOM_COLOR_DELETED,
        )
    }

    data object OnCancelClick : DeleteHighlightColorUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.HIGHLIGHT_CUSTOM_COLOR_DELETE_CANCELLED,
            params = emptyMap(),
        )
    }
}
