package com.quare.bibleplanner.feature.subscriptiondetails.presentation.model

import com.quare.bibleplanner.core.presentation.UiEvent
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics

sealed interface SubscriptionDetailsUiEvent : UiEvent {
    // Why: tracked in the ViewModel, only for the first close a dialog reports.
    data object Dismiss : SubscriptionDetailsUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.SUBSCRIPTION_DETAILS_DISMISSED,
        )
    }

    // Why: tracked in the ViewModel, with the store of the subscription, only when the store's page is opened.
    data object OnManageSubscriptionClick : SubscriptionDetailsUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.SUBSCRIPTION_MANAGE_CLICKED,
        )
    }

    // Why: a UI that has nothing to draw without an active subscription closes the route; not a user action.
    data object OnNothingToShow : SubscriptionDetailsUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }
}
