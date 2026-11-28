@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.studysuggestion.presentation.model.StudySuggestionUiAction
import com.quare.bibleplanner.feature.studysuggestion.presentation.model.StudySuggestionUiEvent
import com.quare.bibleplanner.feature.studysuggestion.presentation.viewmodel.StudySuggestionViewModel
import org.koin.mp.KoinPlatform

/*
 * Why: TypeScript can't use a Loadable or an enum, so the study suggestion settings cross as plain values: settings is
 * null while they load, and modes lists every StudySuggestionMode key ("dialog", "banner") in the order to show them.
 */
class JsStudySuggestionState internal constructor(
    val settings: JsStudySuggestionSettings?,
    val modes: Array<String>,
    val isSyncEnabled: Boolean,
    val isLoggedIn: Boolean,
)

// Why: mode is the StudySuggestionMode key ("dialog", "banner").
class JsStudySuggestionSettings internal constructor(
    val isEnabled: Boolean,
    val mode: String,
)

/*
 * Why: the study suggestion sheet, a dialog route. React reaches its ViewModel through this presenter, which maps its
 * state to exported types and clears its ViewModelHolder on dispose(). The other UIs decide which event a tap sends
 * from the state (a mode while the suggestion is off, the sync switch logged out), so the presenter does it here, once.
 */
class StudySuggestionPresenter {
    private val holder = ViewModelHolder(StudySuggestionViewModel::class) { KoinPlatform.getKoin().get() }

    fun observeState(onChange: (JsStudySuggestionState) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state -> onChange(state.toJs()) }
        return JsWatch(watch::cancel)
    }

    // Why: key is "enabled", "disabled" or "mode_blocked", which the web translates.
    fun observeMessage(onMessage: (String) -> Unit): JsWatch {
        val watch = holder.viewModel.actionWatcher.observe { action ->
            when (action) {
                is StudySuggestionUiAction.ShowSnackbar -> onMessage(action.message.name.lowercase())
            }
        }
        return JsWatch(watch::cancel)
    }

    fun handleToggle(isNewValueOn: Boolean) {
        send(StudySuggestionUiEvent.OnToggleClick(isNewValueOn))
    }

    // Why: a key that names no mode (a stale render) is ignored, and nothing is sent while the settings load.
    fun handleModeClick(mode: String) {
        val event = holder.viewModel.uiState.value
            .toModeClickEvent(mode) ?: return
        send(event)
    }

    fun handleSyncToggle(isOn: Boolean) {
        send(StudySuggestionUiEvent.SyncToggleClicked(isOn))
    }

    // Why: logged out, the switch stays tappable, so the tap can explain that syncing needs an account.
    fun handleSyncBlockedClick() {
        send(StudySuggestionUiEvent.SyncToggleBlockedClicked)
    }

    fun handleDismiss() {
        send(StudySuggestionUiEvent.OnDismiss)
    }

    fun dispose() {
        holder.clear()
    }

    private fun send(event: StudySuggestionUiEvent) {
        holder.viewModel.onEvent(event)
    }
}
