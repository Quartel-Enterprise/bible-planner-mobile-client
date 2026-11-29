@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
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
 * Why: the Pro subscription's details, a dialog route. Its ViewModel only reads the subscription, so closing pops the
 * route through the Navigator, as the Compose entry does.
 */
class SubscriptionDetailsPresenter {
    private val koin = KoinPlatform.getKoin()
    private val holder = ViewModelHolder(SubscriptionDetailsViewModel::class) { koin.get() }

    fun observeState(onChange: (JsSubscriptionDetailsState) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state -> onChange(state.toJs()) }
        return JsWatch(watch::cancel)
    }

    fun handleClose() {
        koin.get<Navigator>().navigateBack()
    }

    fun dispose() {
        holder.clear()
    }
}
