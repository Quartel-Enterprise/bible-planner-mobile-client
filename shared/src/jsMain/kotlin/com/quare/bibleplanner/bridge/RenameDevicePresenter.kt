@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.model.route.RenameDeviceNavRoute
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.accountdetails.presentation.model.RenameDeviceUiAction
import com.quare.bibleplanner.feature.accountdetails.presentation.model.RenameDeviceUiEvent
import com.quare.bibleplanner.feature.accountdetails.presentation.viewmodel.RenameDeviceViewModel
import org.koin.core.parameter.parametersOf
import org.koin.mp.KoinPlatform

/*
 * Why: the rename device route's arguments. The presenter of the dialog takes this object back, so TypeScript never
 * builds a route the ViewModel would fail to read; currentName is what the field starts with.
 */
class JsRenameDeviceRoute internal constructor(
    internal val route: RenameDeviceNavRoute,
) {
    val currentName: String get() = route.currentName
}

/*
 * Why: the rename device dialog, a dialog route over account details. Its ViewModel has no state: it renames on confirm
 * and closes itself through the shared back stack either way, reporting a failed rename as it closes.
 */
class RenameDevicePresenter(
    route: JsRenameDeviceRoute,
) {
    private val holder = ViewModelHolder(RenameDeviceViewModel::class) {
        KoinPlatform.getKoin().get { parametersOf(route.route) }
    }

    fun observeError(onError: () -> Unit): JsWatch {
        val watch = holder.viewModel.actionWatcher.observe { action ->
            when (action) {
                RenameDeviceUiAction.ShowError -> onError()
            }
        }
        return JsWatch(watch::cancel)
    }

    fun handleConfirm(newName: String) {
        holder.viewModel.onEvent(RenameDeviceUiEvent.OnConfirmClick(newName))
    }

    fun handleDismiss() {
        holder.viewModel.onEvent(RenameDeviceUiEvent.OnDismiss)
    }

    fun dispose() {
        holder.clear()
    }
}
