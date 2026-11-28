@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.deletenotes.presentation.model.DeleteNotesUiEvent
import com.quare.bibleplanner.feature.deletenotes.presentation.viewmodel.DeleteNotesViewModel
import org.koin.core.parameter.parametersOf
import org.koin.mp.KoinPlatform

/*
 * Why: the confirmation the day's clear notes button opens, a dialog route over the day. Its ViewModel has no state:
 * it deletes the notes on confirm and closes itself through the shared back stack either way.
 */
class DeleteNotesPresenter(
    route: JsDeleteNotesRoute,
) {
    private val holder = ViewModelHolder(DeleteNotesViewModel::class) {
        KoinPlatform.getKoin().get { parametersOf(route.route) }
    }

    fun handleConfirm() {
        holder.viewModel.onEvent(DeleteNotesUiEvent.OnConfirmDelete)
    }

    fun handleCancel() {
        holder.viewModel.onEvent(DeleteNotesUiEvent.OnCancel)
    }

    fun dispose() {
        holder.clear()
    }
}
