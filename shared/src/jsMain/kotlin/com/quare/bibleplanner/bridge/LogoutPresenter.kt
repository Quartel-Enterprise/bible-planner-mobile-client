@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.logout.presentation.model.LogoutUiEvent
import com.quare.bibleplanner.feature.logout.presentation.viewmodel.LogoutViewModel
import org.koin.mp.KoinPlatform

/*
 * Why: TypeScript can't use the sealed LogoutUiState, so it crosses as plain values: status is "idle", "loading" or
 * "pending_changes_error", and phase, while loading only, "syncing" or "ending_session".
 */
class JsLogoutState internal constructor(
    val status: String,
    val phase: String?,
)

/*
 * Why: the sign out confirmation, a dialog route. Its ViewModel signs out and closes the route, staying open to ask
 * again when the pending changes can't sync or the sign out fails.
 */
class LogoutPresenter {
    private val holder = ViewModelHolder(LogoutViewModel::class) { KoinPlatform.getKoin().get() }

    // Why: see toOutcomeKey for the keys.
    fun observeMessage(onMessage: (String) -> Unit): JsWatch =
        holder.viewModel.actionWatcher.observeJs { action -> onMessage(action.toOutcomeKey()) }

    fun observeState(onChange: (JsLogoutState) -> Unit): JsWatch =
        holder.viewModel.stateWatcher.observeJs { state -> onChange(state.toJs()) }

    fun handleConfirm() {
        send(LogoutUiEvent.ConfirmLogoutClick.OnConfirmLogout)
    }

    // Why: signs out without syncing first, offered once the pending changes failed to sync.
    fun handleForceLogout() {
        send(LogoutUiEvent.ConfirmLogoutClick.OnForceLogout)
    }

    fun handleCancel() {
        send(LogoutUiEvent.OnCancel)
    }

    // Why: Escape; the ViewModel ignores it while signing out.
    fun handleDismiss() {
        send(LogoutUiEvent.OnDismiss)
    }

    fun dispose() {
        holder.clear()
    }

    private fun send(event: LogoutUiEvent) {
        holder.viewModel.onEvent(event)
    }
}
