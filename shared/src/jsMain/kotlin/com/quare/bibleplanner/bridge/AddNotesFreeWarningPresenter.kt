@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.model.route.AddNotesFreeWarningNavRoute
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.addnotesfreewarning.presentation.model.AddNotesFreeWarningUiEvent
import com.quare.bibleplanner.feature.addnotesfreewarning.presentation.viewmodel.AddNotesFreeWarningViewModel
import org.koin.core.parameter.parametersOf
import org.koin.mp.KoinPlatform

// Why: the free notes warning's arguments, which its presenter takes back, so TypeScript never builds the route.
class JsAddNotesFreeWarningRoute internal constructor(
    internal val route: AddNotesFreeWarningNavRoute,
)

/*
 * Why: the warning a free user gets on reaching the notes limit, a dialog route over the day, the reader or the
 * annotations. type is "day" or "verse", which notes the limit counts. Its ViewModel has no state: it opens the paywall
 * in its place, or only closes on cancel.
 */
class AddNotesFreeWarningPresenter(
    route: JsAddNotesFreeWarningRoute,
) {
    private val holder = ViewModelHolder(AddNotesFreeWarningViewModel::class) {
        KoinPlatform.getKoin().get { parametersOf(route.route) }
    }

    val maxFreeNotesAmount: Int = route.route.maxFreeNotesAmount
    val type: String = route.route.type.name
        .lowercase()

    fun handleSubscribeClick() {
        holder.viewModel.onEvent(AddNotesFreeWarningUiEvent.OnSubscribeToPro)
    }

    fun handleCancel() {
        holder.viewModel.onEvent(AddNotesFreeWarningUiEvent.OnCancel)
    }

    fun dispose() {
        holder.clear()
    }
}
