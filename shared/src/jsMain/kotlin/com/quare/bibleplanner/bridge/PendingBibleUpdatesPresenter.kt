@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.bibleversion.presentation.PendingBibleUpdatesViewModel
import com.quare.bibleplanner.feature.bibleversion.presentation.model.PendingBibleUpdatesUiEvent
import org.koin.mp.KoinPlatform

// Why: a Long can't cross into TypeScript, so sizeInBytes is a number, null when the server didn't say.
class JsPendingBibleUpdate internal constructor(
    val id: String,
    val name: String,
    val sizeInBytes: Double?,
    val isSelected: Boolean,
)

/*
 * Why: the prompt offering the new revisions of downloaded Bible versions, a dialog route NavigationPresenter opens
 * when the shared rule says so. React reaches its ViewModel through this presenter, which clears its ViewModelHolder on
 * dispose(). The ViewModel closes the prompt itself once it updated, was dismissed, or found nothing to update.
 */
class PendingBibleUpdatesPresenter {
    private val holder = ViewModelHolder(PendingBibleUpdatesViewModel::class) { KoinPlatform.getKoin().get() }

    // Why: called only once the updates load, so the web tells loading apart from the list.
    fun observeUpdates(onChange: (Array<JsPendingBibleUpdate>) -> Unit): JsWatch {
        val watch = holder.viewModel.pendingUpdatesWatcher.observe { items ->
            onChange(
                items
                    .map { item ->
                        JsPendingBibleUpdate(
                            id = item.id,
                            name = item.name,
                            sizeInBytes = item.size?.toDouble(),
                            isSelected = item.isSelected,
                        )
                    }.toTypedArray(),
            )
        }
        return JsWatch(watch::cancel)
    }

    fun handleToggle(versionId: String) {
        send(PendingBibleUpdatesUiEvent.OnToggleVersion(versionId))
    }

    fun handleUpdate() {
        send(PendingBibleUpdatesUiEvent.OnUpdateClick)
    }

    fun handleDismiss() {
        send(PendingBibleUpdatesUiEvent.OnDismissClick)
    }

    fun dispose() {
        holder.clear()
    }

    private fun send(event: PendingBibleUpdatesUiEvent) {
        holder.viewModel.onEvent(event)
    }
}
