package com.quare.bibleplanner.feature.studysuggestion.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import bibleplanner.feature.preferences.study_suggestion.generated.resources.Res
import bibleplanner.feature.preferences.study_suggestion.generated.resources.study_suggestion_disabled_message
import bibleplanner.feature.preferences.study_suggestion.generated.resources.study_suggestion_enabled_message
import bibleplanner.feature.preferences.study_suggestion.generated.resources.study_suggestion_mode_blocked_message
import bibleplanner.feature.preferences.study_suggestion.generated.resources.study_suggestion_title
import com.quare.bibleplanner.core.model.route.StudySuggestionNavRoute
import com.quare.bibleplanner.core.model.route.getSheetPane
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarController
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarMessage
import com.quare.bibleplanner.feature.studysuggestion.presentation.model.StudySuggestionMessage
import com.quare.bibleplanner.feature.studysuggestion.presentation.model.StudySuggestionUiAction
import com.quare.bibleplanner.feature.studysuggestion.presentation.model.StudySuggestionUiEvent
import com.quare.bibleplanner.feature.studysuggestion.presentation.viewmodel.StudySuggestionViewModel
import com.quare.bibleplanner.ui.component.ResponsiveDialogSheet
import com.quare.bibleplanner.ui.utils.ActionCollector
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

fun EntryProviderScope<NavKey>.studySuggestionSettings() {
    entry<StudySuggestionNavRoute>(metadata = getSheetPane()) {
        val viewModel = koinViewModel<StudySuggestionViewModel>()
        val uiState by viewModel.uiState.collectAsState()

        StudySuggestionUiActionCollector(uiActionFlow = viewModel.uiAction)

        ResponsiveDialogSheet(
            onCloseClick = { viewModel.onEvent(StudySuggestionUiEvent.OnDismiss) },
            title = stringResource(Res.string.study_suggestion_title),
        ) {
            StudySuggestionContent(
                uiState = uiState,
                onEvent = viewModel::onEvent,
            )
        }
    }
}

@Composable
private fun StudySuggestionUiActionCollector(uiActionFlow: Flow<StudySuggestionUiAction>) {
    val appSnackbarController = koinInject<AppSnackbarController>()
    ActionCollector(uiActionFlow) { action ->
        when (action) {
            is StudySuggestionUiAction.ShowSnackbar -> {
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

private fun StudySuggestionMessage.toStringResource(): StringResource = when (this) {
    StudySuggestionMessage.ENABLED -> Res.string.study_suggestion_enabled_message
    StudySuggestionMessage.DISABLED -> Res.string.study_suggestion_disabled_message
    StudySuggestionMessage.MODE_BLOCKED -> Res.string.study_suggestion_mode_blocked_message
}
