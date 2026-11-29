@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.model.route.DeleteVersionNavRoute
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.deleteversion.presentation.model.DeleteVersionUiEvent
import com.quare.bibleplanner.feature.deleteversion.presentation.model.DeleteVersionUiState
import com.quare.bibleplanner.feature.deleteversion.presentation.viewmodel.DeleteVersionViewModel
import org.koin.core.parameter.parametersOf
import org.koin.mp.KoinPlatform

// Why: the presenter takes this object back, so TypeScript never builds a route the ViewModel would fail to read.
class JsDeleteVersionRoute internal constructor(
    internal val route: DeleteVersionNavRoute,
) {
    val versionId: String get() = route.versionId
}

/*
 * Why: the confirmation the Bible version sheet's delete button opens, a dialog route over it. Its ViewModel deletes
 * the download on confirm and closes itself through the shared back stack, or goes back to asking when it fails.
 */
class DeleteVersionPresenter(
    route: JsDeleteVersionRoute,
) {
    private val holder = ViewModelHolder(DeleteVersionViewModel::class) {
        KoinPlatform.getKoin().get { parametersOf(route.route) }
    }

    // Why: true while the download is being deleted.
    fun observeIsDeleting(onChange: (Boolean) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state -> onChange(state == DeleteVersionUiState.Loading) }
        return JsWatch(watch::cancel)
    }

    fun handleConfirm() {
        holder.viewModel.onEvent(DeleteVersionUiEvent.OnConfirmDelete)
    }

    fun handleCancel() {
        holder.viewModel.onEvent(DeleteVersionUiEvent.OnCancel)
    }

    fun dispose() {
        holder.clear()
    }
}
