package com.quare.bibleplanner.feature.subscriptiondetails.presentation.model

sealed interface SubscriptionDetailsUiAction {
    data class OpenLink(
        val url: String,
    ) : SubscriptionDetailsUiAction
}
