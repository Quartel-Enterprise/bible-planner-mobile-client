package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.preferences.studysuggestion.domain.model.StudySuggestionMode
import com.quare.bibleplanner.feature.studysuggestion.presentation.model.StudySuggestionUiEvent
import com.quare.bibleplanner.feature.studysuggestion.presentation.model.StudySuggestionUiState
import software.quare.loadable.valueOrNull

/*
 * Why: the mapping of StudySuggestionPresenter lives in a file that isn't @JsExport, so its helpers stay out of the
 * library's exports (and their names can't clash there).
 */
internal fun StudySuggestionUiState.toJs(): JsStudySuggestionState = JsStudySuggestionState(
    settings = settings.valueOrNull()?.let { loaded ->
        JsStudySuggestionSettings(
            isEnabled = loaded.isEnabled,
            mode = loaded.mode.key,
        )
    },
    modes = StudySuggestionMode.entries.map { mode -> mode.key }.toTypedArray(),
    isSyncEnabled = isSyncEnabled,
    isLoggedIn = isLoggedIn,
)

// Why: with the suggestion off the modes stay tappable, so the tap can explain why they can't be chosen.
internal fun StudySuggestionUiState.toModeClickEvent(modeKey: String): StudySuggestionUiEvent? {
    val loaded = settings.valueOrNull() ?: return null
    val mode = StudySuggestionMode.entries.firstOrNull { mode -> mode.key == modeKey } ?: return null
    return if (loaded.isEnabled) StudySuggestionUiEvent.OnModeClick(mode) else StudySuggestionUiEvent.OnBlockedModeClick
}

// Why: logged out, the switch stays tappable, so the tap can explain that syncing needs an account.
internal fun StudySuggestionUiState.toSyncToggleEvent(isNewValueOn: Boolean): StudySuggestionUiEvent = if (isLoggedIn) {
    StudySuggestionUiEvent.SyncToggleClicked(isNewValueOn)
} else {
    StudySuggestionUiEvent.SyncToggleBlockedClicked
}

private val StudySuggestionMode.key: String
    get() = name.lowercase()
