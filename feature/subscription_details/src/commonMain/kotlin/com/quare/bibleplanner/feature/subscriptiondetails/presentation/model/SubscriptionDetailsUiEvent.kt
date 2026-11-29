package com.quare.bibleplanner.feature.subscriptiondetails.presentation.model

import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics
import com.quare.bibleplanner.ui.utils.presentation.UiEvent

sealed interface SubscriptionDetailsUiEvent : UiEvent {
    data object Dismiss : SubscriptionDetailsUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.SUBSCRIPTION_DETAILS_DISMISSED,
            params = emptyMap(),
        )
    }

    // Why: a UI that has nothing to draw without an active subscription closes the route; not a user action.
    data object OnNothingToShow : SubscriptionDetailsUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }
}
