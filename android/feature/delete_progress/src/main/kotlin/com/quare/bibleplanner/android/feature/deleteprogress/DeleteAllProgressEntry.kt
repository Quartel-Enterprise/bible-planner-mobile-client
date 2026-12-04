package com.quare.bibleplanner.android.feature.deleteprogress

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.DialogSceneStrategy
import com.quare.bibleplanner.android.designsystem.action.ActionCollector
import com.quare.bibleplanner.android.designsystem.theme.ExpressiveTheme
import com.quare.bibleplanner.core.model.route.DeleteAllProgressNavRoute
import com.quare.bibleplanner.feature.deleteprogress.presentation.model.DeleteAllProgressUiAction
import com.quare.bibleplanner.feature.deleteprogress.presentation.viewmodel.DeleteAllProgressViewModel
import org.koin.compose.viewmodel.koinViewModel

internal fun DeleteAllProgressNavRoute.toNavEntry(): NavEntry<NavKey> = NavEntry(
    key = this,
    metadata = DialogSceneStrategy.dialog(),
) {
    val viewModel = koinViewModel<DeleteAllProgressViewModel>()
    val uiState by viewModel.uiState.collectAsState()
    var errorCount by rememberSaveable { mutableIntStateOf(0) }
    ActionCollector(viewModel.uiAction) { action ->
        when (action) {
            DeleteAllProgressUiAction.ShowError -> errorCount++
        }
    }
    ExpressiveTheme {
        DeleteAllProgressContent(
            uiState = uiState,
            errorCount = errorCount,
            onEvent = viewModel::onEvent,
        )
    }
}
