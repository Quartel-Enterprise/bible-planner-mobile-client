package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsUiState

/*
 * Why: the mapping of SubscriptionDetailsPresenter lives in a file that isn't @JsExport, so its helpers stay out of the
 * library's exports (and their names can't clash there).
 */
internal fun SubscriptionDetailsUiState.toJs(): JsSubscriptionDetailsState = when (this) {
    SubscriptionDetailsUiState.Loading -> createEmptySubscriptionDetailsState(status = "loading")

    SubscriptionDetailsUiState.Error -> createEmptySubscriptionDetailsState(status = "error")

    is SubscriptionDetailsUiState.Loaded -> JsSubscriptionDetailsState(
        status = "loaded",
        planType = planType.name.lowercase(),
        purchaseDate = purchaseDate?.toString(),
        expirationDate = expirationDate?.toString(),
        willRenew = willRenew,
        store = store?.name?.lowercase(),
    )
}

private fun createEmptySubscriptionDetailsState(status: String): JsSubscriptionDetailsState =
    JsSubscriptionDetailsState(
        status = status,
        planType = null,
        purchaseDate = null,
        expirationDate = null,
        willRenew = false,
        store = null,
    )
