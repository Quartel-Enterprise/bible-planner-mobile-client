@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.editplanstartdate.presentation.model.EditPlanStartDateUiEvent
import com.quare.bibleplanner.feature.editplanstartdate.presentation.model.EditPlanStartDateUiState
import com.quare.bibleplanner.feature.editplanstartdate.presentation.viewmodel.EditPlanStartDateViewModel
import org.koin.mp.KoinPlatform

/*
 * Why: the plan start date editor, a dialog route. TypeScript can't use the sealed state or a Long, so the date it
 * starts from crosses as an ISO date ("2026-01-31"): the stored start date, or today when the plan has none.
 */
class JsEditPlanStartDate internal constructor(
    val initialDate: String,
)

/*
 * Why: React reaches the editor's ViewModel through this presenter, which clears its ViewModelHolder on dispose(). The
 * ViewModel saves the date and pops the dialog from the shared back stack, or only pops it on dismiss.
 */
class EditPlanStartDatePresenter {
    private val holder = ViewModelHolder(EditPlanStartDateViewModel::class) { KoinPlatform.getKoin().get() }

    // Why: null while the stored start date loads.
    fun observeState(onChange: (JsEditPlanStartDate?) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state ->
            onChange(
                (state as? EditPlanStartDateUiState.Loaded)?.let { loaded ->
                    JsEditPlanStartDate(loaded.initialTimestamp.toUtcIsoDate())
                },
            )
        }
        return JsWatch(watch::cancel)
    }

    // Why: date is an ISO date; a malformed one changes nothing.
    fun handleDateSelected(date: String) {
        val utcDateMillis = date.toUtcDateMillis() ?: return
        holder.viewModel.onEvent(EditPlanStartDateUiEvent.OnDateSelected(utcDateMillis))
    }

    fun handleDismiss() {
        holder.viewModel.onEvent(EditPlanStartDateUiEvent.OnDismissDialog)
    }

    fun dispose() {
        holder.clear()
    }
}
