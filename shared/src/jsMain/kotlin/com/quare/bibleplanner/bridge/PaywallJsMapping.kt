package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.feature.paywall.domain.model.SubscriptionPlanType
import com.quare.bibleplanner.feature.paywall.presentation.model.FixedPremiumFeature
import com.quare.bibleplanner.feature.paywall.presentation.model.PaywallLegalLink
import com.quare.bibleplanner.feature.paywall.presentation.model.PaywallUiAction
import com.quare.bibleplanner.feature.paywall.presentation.model.PaywallUiState
import com.quare.bibleplanner.feature.paywall.presentation.model.PremiumFeature
import com.quare.bibleplanner.feature.paywall.presentation.model.SubscriptionPlanPresentationModel
import com.quare.bibleplanner.feature.paywall.presentation.model.UnlimitedNotesPremiumFeature

/*
 * Why: the mapping of PaywallPresenter lives in a file that isn't @JsExport, so its helpers stay out of the library's
 * exports (and their names can't clash there).
 */
internal fun PaywallUiState.toJs(): JsPaywallState = when (this) {
    PaywallUiState.Loading -> createEmptyPaywallState(status = "loading")

    PaywallUiState.Error -> createEmptyPaywallState(status = "error")

    is PaywallUiState.Success -> JsPaywallState(
        status = "success",
        plans = subscriptionPlans.map { plan -> plan.toJs() }.toTypedArray(),
        features = premiumFeatures.map { feature -> feature.toJs() }.toTypedArray(),
        isPurchasing = isPurchasing,
        storeName = storeName,
    )
}

internal fun PaywallUiAction.ShowError.toJs(): JsPaywallError = JsPaywallError(
    error = error.name.lowercase(),
    storeName = storeName,
)

internal fun String.toSubscriptionPlanTypeOrNull(): SubscriptionPlanType? =
    SubscriptionPlanType.entries.firstOrNull { type -> type.key == this }

internal fun String.toPaywallLegalLinkOrNull(): PaywallLegalLink? =
    PaywallLegalLink.entries.firstOrNull { link -> link.name.lowercase() == this }

private fun createEmptyPaywallState(status: String): JsPaywallState = JsPaywallState(
    status = status,
    plans = emptyArray(),
    features = emptyArray(),
    isPurchasing = false,
    storeName = "",
)

private fun SubscriptionPlanPresentationModel.toJs(): JsPaywallPlan = JsPaywallPlan(
    type = type.key,
    isSelected = isSelected,
    priceDescription = priceDescription,
    savePercentage = savePercentage,
)

private fun PremiumFeature.toJs(): JsPremiumFeature = when (this) {
    is FixedPremiumFeature -> JsPremiumFeature(
        key = name.lowercase(),
        maxFreeNotes = null,
    )

    is UnlimitedNotesPremiumFeature -> JsPremiumFeature(
        key = "unlimited_notes",
        maxFreeNotes = maxFreeNotes,
    )
}

private val SubscriptionPlanType.key: String
    get() = name.lowercase()
