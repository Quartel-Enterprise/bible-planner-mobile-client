package com.quare.bibleplanner.feature.subscriptiondetails.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.SubscriptionDetailsNavRoute
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetSubscriptionStatusFlowUseCase
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsUiEvent
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsUiState
import com.quare.bibleplanner.ui.utils.presentation.TrackedViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class SubscriptionDetailsViewModel(
    private val navigator: Navigator,
    getSubscriptionStatusFlow: GetSubscriptionStatusFlowUseCase?,
    trackEvent: TrackEvent,
) : TrackedViewModel<SubscriptionDetailsUiEvent>(trackEvent) {
    val uiState: StateFlow<SubscriptionDetailsUiState> = (getSubscriptionStatusFlow?.invoke() ?: flowOf(null))
        .map { status ->
            if (status is SubscriptionStatus.Pro) {
                SubscriptionDetailsUiState.Loaded(
                    planType = status.planType,
                    purchaseDate = status.purchaseDate,
                    expirationDate = status.expirationDate,
                    willRenew = status.willRenew,
                    store = status.store,
                )
            } else {
                SubscriptionDetailsUiState.Error
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SubscriptionDetailsUiState.Loading,
        )

    // Why: SwiftUI can't collect a Flow; it observes the screen through this, built only when it asks for it.
    val stateWatcher: FlowWatcher<SubscriptionDetailsUiState> by lazy { FlowWatcher(uiState, viewModelScope) }

    /*
     * Why: a Compose dialog can report one close twice (its close button and onDismissRequest), and a UI with nothing
     * to show closes the route on its own; only the first close counts, so the dismissal is tracked once and never
     * after nothing to show. The pop itself needs no flag: navigateBackFrom only pops while the dialog is on top.
     */
    private var hasLeft = false

    override fun handleEvent(event: SubscriptionDetailsUiEvent) {
        if (hasLeft) return
        hasLeft = true
        if (event == SubscriptionDetailsUiEvent.Dismiss) {
            trackEvent(
                name = AnalyticsEventNames.SUBSCRIPTION_DETAILS_DISMISSED,
                params = emptyMap(),
            )
        }
        navigator.navigateBackFrom(SubscriptionDetailsNavRoute)
    }
}
