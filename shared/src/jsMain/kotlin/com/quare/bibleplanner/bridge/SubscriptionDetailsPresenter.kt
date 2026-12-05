@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsUiAction
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsUiEvent
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.viewmodel.SubscriptionDetailsViewModel
import org.koin.mp.KoinPlatform

/*
 * Why: TypeScript can't use the sealed SubscriptionDetailsUiState, so it crosses as plain values: status is "loading",
 * "loaded" or "error" (no Pro subscription), planType the ProPlanType key ("monthly", "annual", "unknown"), the dates
 * local ISO date-times ("2026-01-31T07:05"), and store the PurchaseStore key ("app_store", "play_store", "web"), each
 * null when unknown or while it isn't "loaded".
 */
class JsSubscriptionDetailsState internal constructor(
    val status: String,
    val planType: String?,
    val purchaseDate: String?,
    val expirationDate: String?,
    val willRenew: Boolean,
    val store: String?,
)

/*
 * Why: the Pro subscription's details, a dialog route. Closing goes through its ViewModel, which tracks the dismissal and
 * pops the route, as it does for the other UIs. Managing the subscription goes through it too: it tracks the click and
 * hands back the page of the store where the subscription was bought, for React to open.
 */
class SubscriptionDetailsPresenter {
    private val koin = KoinPlatform.getKoin()
    private val holder = ViewModelHolder(SubscriptionDetailsViewModel::class) { koin.get() }

    fun observeState(onChange: (JsSubscriptionDetailsState) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state -> onChange(state.toJs()) }
        return JsWatch(watch::cancel)
    }

    fun observeOpenLink(onOpenLink: (String) -> Unit): JsWatch {
        val watch = holder.viewModel.actionWatcher.observe { action ->
            when (action) {
                is SubscriptionDetailsUiAction.OpenLink -> onOpenLink(action.url)
            }
        }
        return JsWatch(watch::cancel)
    }

    fun handleManageSubscription() {
        holder.viewModel.onEvent(SubscriptionDetailsUiEvent.OnManageSubscriptionClick)
    }

    fun handleClose() {
        holder.viewModel.onEvent(SubscriptionDetailsUiEvent.Dismiss)
    }

    // Why: closing the "error" state (no Pro subscription to describe) isn't tracked as a dismissal, as on the other UIs.
    fun handleNothingToShow() {
        holder.viewModel.onEvent(SubscriptionDetailsUiEvent.OnNothingToShow)
    }

    fun dispose() {
        holder.clear()
    }
}
