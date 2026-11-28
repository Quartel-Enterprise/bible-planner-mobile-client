package com.quare.bibleplanner.feature.donation.pixqr.presentation

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.DialogSceneStrategy
import com.quare.bibleplanner.core.model.route.PixQrNavRoute
import com.quare.bibleplanner.ui.utils.ActionCollector
import kotlinx.coroutines.flow.Flow
import org.koin.compose.viewmodel.koinViewModel

fun EntryProviderScope<NavKey>.pixQr() {
    entry<PixQrNavRoute>(metadata = DialogSceneStrategy.dialog()) {
        val viewModel = koinViewModel<PixQrViewModel>()

        PixQrActionCollector(flow = viewModel.uiAction)

        PixQrDialog(
            onEvent = viewModel::onEvent,
        )
    }
}

@Composable
private fun PixQrActionCollector(flow: Flow<PixQrUiAction>) {
    ActionCollector(flow) { action ->
        when (action) {
            is PixQrUiAction.ShareQrCode -> PixQrCode.share(action.message)
        }
    }
}
