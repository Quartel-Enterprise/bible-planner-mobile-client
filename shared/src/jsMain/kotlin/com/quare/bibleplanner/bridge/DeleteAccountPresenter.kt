@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.deleteaccount.presentation.model.DeleteAccountUiEvent
import com.quare.bibleplanner.feature.deleteaccount.presentation.viewmodel.DeleteAccountViewModel
import org.koin.mp.KoinPlatform

/*
 * Why: TypeScript can't use the sealed status or the PurchaseStore enum, so the dialog crosses as plain values: status
 * is "idle", "deleting" or "deleted", phase, while deleting only, "deleting_data" or "closing_account", and
 * subscriptionStore, for a Pro subscriber only, "app_store", "play_store" or "web". confirmationKeyword is the word the
 * ViewModel checks, null while it loads, so the hint can never drift from the check.
 */
class JsDeleteAccountState internal constructor(
    val status: String,
    val phase: String?,
    val confirmationText: String,
    val isConfirmEnabled: Boolean,
    val subscriptionStore: String?,
    val confirmationKeyword: String?,
)

/*
 * Why: the delete account dialog, a dialog route. Its ViewModel checks the typed keyword, deletes the account and closes
 * the route; it ignores the cancel and dismiss events while it works.
 */
class DeleteAccountPresenter {
    private val holder = ViewModelHolder(DeleteAccountViewModel::class) { KoinPlatform.getKoin().get() }

    fun observeState(onChange: (JsDeleteAccountState) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state -> onChange(state.toJs()) }
        return JsWatch(watch::cancel)
    }

    /*
     * Why: key is "success", emitted as the dialog closes (the web shows it on the root's snackbar), or "error", emitted
     * while it stays open to ask again.
     */
    fun observeMessage(onMessage: (String) -> Unit): JsWatch {
        val watch = holder.viewModel.actionWatcher.observe { action -> onMessage(action.toOutcomeKey()) }
        return JsWatch(watch::cancel)
    }

    fun handleConfirmationTextChange(text: String) {
        send(DeleteAccountUiEvent.OnConfirmationTextChange(text))
    }

    fun handleConfirm() {
        send(DeleteAccountUiEvent.OnConfirmDelete)
    }

    fun handleCancel() {
        send(DeleteAccountUiEvent.OnCancel)
    }

    fun handleDismiss() {
        send(DeleteAccountUiEvent.OnDismiss)
    }

    fun dispose() {
        holder.clear()
    }

    private fun send(event: DeleteAccountUiEvent) {
        holder.viewModel.onEvent(event)
    }
}
