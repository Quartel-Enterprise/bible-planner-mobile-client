@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.model.legal.LegalUrl
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.paywall.presentation.model.PaywallLegalLink
import com.quare.bibleplanner.feature.paywall.presentation.model.PaywallUiAction
import com.quare.bibleplanner.feature.paywall.presentation.model.PaywallUiEvent
import com.quare.bibleplanner.feature.paywall.presentation.viewmodel.PaywallViewModel
import org.koin.core.parameter.parametersOf
import org.koin.mp.KoinPlatform

/*
 * Why: TypeScript can't use the sealed PaywallUiState, so it crosses as plain values: status is "loading", "success"
 * or "error", and the plans and features are empty until it is "success". storeName names where the payment goes
 * ("Stripe" on the web, which pays through a browser checkout).
 */
class JsPaywallState internal constructor(
    val status: String,
    val plans: Array<JsPaywallPlan>,
    val features: Array<JsPremiumFeature>,
    val isPurchasing: Boolean,
    val storeName: String,
)

/*
 * Why: type is the SubscriptionPlanType key ("monthly", "annual"), priceDescription the store's formatted price for one
 * period, and savePercentage what the plan saves against the other, null when it saves nothing.
 */
class JsPaywallPlan internal constructor(
    val type: String,
    val isSelected: Boolean,
    val priceDescription: String,
    val savePercentage: Int?,
)

/*
 * Why: key is the FixedPremiumFeature key ("ai_day_study", "ad_free"...) or "unlimited_notes", the one feature that
 * carries a value: maxFreeNotes, the free plan's note limit, null for every other feature.
 */
class JsPremiumFeature internal constructor(
    val key: String,
    val maxFreeNotes: Int?,
)

/*
 * Why: a failed purchase or restore. error is the PaywallError key ("purchase_cancelled", "network",
 * "restore_purchase_failed"...), and storeName the store the restore message names.
 */
class JsPaywallError internal constructor(
    val error: String,
    val storeName: String,
)

/*
 * Why: the paywall, a screen route. React reaches its ViewModel through this presenter, which maps its state to
 * exported types and clears its ViewModelHolder on dispose(). On the web the purchase opens the billing provider's
 * checkout in a new tab (the web graph's billing, shared with the Mac app), so the screen only starts it and shows
 * the error the ViewModel reports. The legal links under the subscribe button come from LegalUrl, so TypeScript never
 * copies them: React draws them as real links to those addresses, and a click goes through the ViewModel, which tracks
 * it and hands the address back to open.
 */
class PaywallPresenter(
    route: JsPaywallRoute,
) {
    private val holder = ViewModelHolder(PaywallViewModel::class) {
        KoinPlatform.getKoin().get { parametersOf(route.route) }
    }

    val termsOfServiceUrl: String = LegalUrl.TERMS_OF_SERVICE

    val privacyPolicyUrl: String = LegalUrl.PRIVACY_POLICY

    fun observeState(onChange: (JsPaywallState) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state -> onChange(state.toJs()) }
        return JsWatch(watch::cancel)
    }

    fun observeError(onError: (JsPaywallError) -> Unit): JsWatch {
        val watch = holder.viewModel.actionWatcher.observe { action ->
            when (action) {
                is PaywallUiAction.ShowError -> onError(action.toJs())
                is PaywallUiAction.OpenLink -> Unit
            }
        }
        return JsWatch(watch::cancel)
    }

    fun observeOpenLink(onOpenLink: (String) -> Unit): JsWatch {
        val watch = holder.viewModel.actionWatcher.observe { action ->
            when (action) {
                is PaywallUiAction.OpenLink -> onOpenLink(action.url)
                is PaywallUiAction.ShowError -> Unit
            }
        }
        return JsWatch(watch::cancel)
    }

    // Why: a key that names no plan (a stale render) is ignored.
    fun handlePlanSelect(type: String) {
        val planType = type.toSubscriptionPlanTypeOrNull() ?: return
        send(PaywallUiEvent.OnPlanSelected(planType))
    }

    fun handleSubscribe() {
        send(PaywallUiEvent.OnStartProJourneyClick)
    }

    fun handleRestore() {
        send(PaywallUiEvent.OnRestorePurchases)
    }

    fun handleRetry() {
        send(PaywallUiEvent.OnRetryClick)
    }

    // Why: link is the PaywallLegalLink key ("terms_of_service", "privacy_policy"); one that names no link is ignored.
    fun handleLegalLinkClick(link: String) {
        val legalLink = PaywallLegalLink.entries.firstOrNull { it.name.lowercase() == link } ?: return
        send(PaywallUiEvent.OnLegalLinkClick(legalLink))
    }

    fun handleBack() {
        send(PaywallUiEvent.OnBackClick)
    }

    fun dispose() {
        holder.clear()
    }

    private fun send(event: PaywallUiEvent) {
        holder.viewModel.onEvent(event)
    }
}
