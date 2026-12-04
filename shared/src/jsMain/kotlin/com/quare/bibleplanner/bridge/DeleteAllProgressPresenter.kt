@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.deleteprogress.presentation.model.DeleteAllProgressUiAction
import com.quare.bibleplanner.feature.deleteprogress.presentation.model.DeleteAllProgressUiEvent
import com.quare.bibleplanner.feature.deleteprogress.presentation.model.DeleteAllProgressUiState
import com.quare.bibleplanner.feature.deleteprogress.presentation.viewmodel.DeleteAllProgressViewModel
import org.koin.mp.KoinPlatform

/*
 * Why: the delete all progress confirmation, a dialog route. Its ViewModel resets the progress and closes the route,
 * going back to asking when the reset fails. The state crosses as its key ("idle", "loading", "success"), since
 * TypeScript can't use the sealed DeleteAllProgressUiState.
 */
class DeleteAllProgressPresenter {
    private val holder = ViewModelHolder(DeleteAllProgressViewModel::class) { KoinPlatform.getKoin().get() }

    fun observeStatus(onChange: (String) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state -> onChange(state.toStatusKey()) }
        return JsWatch(watch::cancel)
    }

    // Why: the confirmation drops the cloud and the account from its text when nobody is signed in.
    fun observeSignedIn(onChange: (Boolean) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state ->
            if (state is DeleteAllProgressUiState.Idle) onChange(state.isSignedIn)
        }
        return JsWatch(watch::cancel)
    }

    /*
     * Why: a reset that fails within one frame may never report its loading state, so the failure comes as its own
     * call.
     */
    fun observeError(onError: () -> Unit): JsWatch {
        val watch = holder.viewModel.actionWatcher.observe { action ->
            when (action) {
                DeleteAllProgressUiAction.ShowError -> onError()
            }
        }
        return JsWatch(watch::cancel)
    }

    fun handleConfirm() {
        holder.viewModel.onEvent(DeleteAllProgressUiEvent.OnConfirmDelete)
    }

    fun handleCancel() {
        holder.viewModel.onEvent(DeleteAllProgressUiEvent.OnCancel)
    }

    fun dispose() {
        holder.clear()
    }
}
