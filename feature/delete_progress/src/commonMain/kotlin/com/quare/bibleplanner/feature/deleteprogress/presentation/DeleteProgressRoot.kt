package com.quare.bibleplanner.feature.deleteprogress.presentation

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.DialogSceneStrategy
import com.quare.bibleplanner.core.model.route.DeleteAllProgressNavRoute
import com.quare.bibleplanner.feature.deleteprogress.presentation.model.DeleteAllProgressUiAction
import com.quare.bibleplanner.feature.deleteprogress.presentation.viewmodel.DeleteAllProgressViewModel
import com.quare.bibleplanner.ui.utils.ActionCollector
import org.koin.compose.viewmodel.koinViewModel

fun EntryProviderScope<NavKey>.deleteProgress() {
    entry<DeleteAllProgressNavRoute>(metadata = DialogSceneStrategy.dialog()) {
        val viewModel = koinViewModel<DeleteAllProgressViewModel>()
        val uiState by viewModel.uiState.collectAsState()
        var hasError by rememberSaveable { mutableStateOf(false) }
        ActionCollector(viewModel.uiAction) { action ->
            when (action) {
                DeleteAllProgressUiAction.ShowError -> hasError = true
            }
        }
        DeleteAllProgressScreen(
            uiState = uiState,
            hasError = hasError,
            onEvent = viewModel::onEvent,
        )
    }
}
