package com.quare.bibleplanner.feature.dayreadingcomplete.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.route.DayReadingCompleteNavRoute
import com.quare.bibleplanner.core.model.route.getSheetPane
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarController
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarMessage
import com.quare.bibleplanner.feature.dayreadingcomplete.presentation.model.DayReadingCompleteUiAction
import com.quare.bibleplanner.feature.dayreadingcomplete.presentation.model.DayReadingCompleteUiEvent
import com.quare.bibleplanner.feature.dayreadingcomplete.presentation.viewmodel.DayReadingCompleteViewModel
import com.quare.bibleplanner.ui.component.ResponsiveDialogSheet
import com.quare.bibleplanner.ui.utils.ActionCollector
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.getString
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

fun EntryProviderScope<NavKey>.dayReadingComplete() {
    entry<DayReadingCompleteNavRoute>(metadata = getSheetPane()) { route ->
        val viewModel = koinViewModel<DayReadingCompleteViewModel> { parametersOf(route) }
        val uiState by viewModel.uiState.collectAsState()

        DayReadingCompleteUiActionCollector(uiActionFlow = viewModel.uiAction)

        ResponsiveDialogSheet(
            onCloseClick = { viewModel.onEvent(DayReadingCompleteUiEvent.OnDismiss) },
        ) {
            DayReadingCompleteSheet(
                uiState = uiState,
                onEvent = viewModel::onEvent,
            )
        }
    }
}

@Composable
private fun DayReadingCompleteUiActionCollector(uiActionFlow: Flow<DayReadingCompleteUiAction>) {
    val appSnackbarController = koinInject<AppSnackbarController>()
    ActionCollector(uiActionFlow) { action ->
        when (action) {
            is DayReadingCompleteUiAction.ShowSnackBar -> {
                appSnackbarController.show(
                    AppSnackbarMessage.Resource(
                        loadText = { getString(action.message.toStringResource()) },
                        isDismissible = true,
                    ),
                )
            }
        }
    }
}
