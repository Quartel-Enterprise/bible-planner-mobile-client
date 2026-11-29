package com.quare.bibleplanner.feature.subscriptiondetails.presentation

import androidx.compose.ui.window.DialogProperties
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.DialogSceneStrategy
import com.quare.bibleplanner.core.model.route.SubscriptionDetailsNavRoute
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsUiEvent
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.viewmodel.SubscriptionDetailsViewModel
import org.koin.compose.viewmodel.koinViewModel

fun EntryProviderScope<NavKey>.subscriptionDetails() {
    entry<SubscriptionDetailsNavRoute>(
        metadata = DialogSceneStrategy.dialog(DialogProperties(usePlatformDefaultWidth = false)),
    ) {
        val viewModel = koinViewModel<SubscriptionDetailsViewModel>()
        SubscriptionDetailsDialog(
            onDismiss = { viewModel.onEvent(SubscriptionDetailsUiEvent.Dismiss) },
            viewModel = viewModel,
        )
    }
}
