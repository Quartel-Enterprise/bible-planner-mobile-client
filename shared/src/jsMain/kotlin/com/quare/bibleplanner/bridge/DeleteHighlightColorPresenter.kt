@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.model.route.DeleteHighlightColorNavRoute
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.read.presentation.deletecolor.DeleteHighlightColorUiAction
import com.quare.bibleplanner.feature.read.presentation.deletecolor.DeleteHighlightColorUiEvent
import com.quare.bibleplanner.feature.read.presentation.deletecolor.DeleteHighlightColorViewModel
import org.koin.core.parameter.parametersOf
import org.koin.mp.KoinPlatform

// Why: the custom color's removal arguments, which its presenter takes back, so TypeScript never builds the route.
class JsDeleteHighlightColorRoute internal constructor(
    internal val route: DeleteHighlightColorNavRoute,
)

/*
 * Why: the confirmation the verse selection panel opens to take a custom color out of the palette, a dialog route. Its
 * ViewModel has no state: it removes the color (keeping its highlights or not) and closes itself through the shared
 * back stack, or only closes on cancel.
 */
class DeleteHighlightColorPresenter(
    route: JsDeleteHighlightColorRoute,
) {
    private val holder = ViewModelHolder(DeleteHighlightColorViewModel::class) {
        KoinPlatform.getKoin().get { parametersOf(route.route) }
    }

    // Why: the other UIs show the root's snackbar once the color is gone, saying whether its highlights stayed.
    fun observeDeletion(onDeleted: (Boolean) -> Unit): JsWatch {
        val watch = holder.viewModel.actionWatcher.observe { action ->
            when (action) {
                is DeleteHighlightColorUiAction.NotifyDeletion -> onDeleted(action.hasKeptHighlights)
            }
        }
        return JsWatch(watch::cancel)
    }

    fun handleConfirm(shouldKeepHighlights: Boolean) {
        holder.viewModel.onEvent(DeleteHighlightColorUiEvent.OnConfirmClick(shouldKeepHighlights))
    }

    fun handleCancel() {
        holder.viewModel.onEvent(DeleteHighlightColorUiEvent.OnCancelClick)
    }

    fun dispose() {
        holder.clear()
    }
}
