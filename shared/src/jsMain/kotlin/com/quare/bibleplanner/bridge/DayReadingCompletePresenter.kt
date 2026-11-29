@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.model.route.DayReadingCompleteNavRoute
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.dayreadingcomplete.presentation.model.DayReadingCompleteUiAction
import com.quare.bibleplanner.feature.dayreadingcomplete.presentation.model.DayReadingCompleteUiEvent
import com.quare.bibleplanner.feature.dayreadingcomplete.presentation.viewmodel.DayReadingCompleteViewModel
import org.koin.core.parameter.parametersOf
import org.koin.mp.KoinPlatform

// Why: the presenter takes this object back, so TypeScript never builds a route the ViewModel would fail to read.
class JsDayReadingCompleteRoute internal constructor(
    internal val route: DayReadingCompleteNavRoute,
) {
    val weekNumber: Int get() = route.weekNumber
    val dayNumber: Int get() = route.dayNumber
}

/*
 * Why: TypeScript can't use the sealed state, a LocalDate, a Loadable or a Kotlin List, so the sheet crosses as plain
 * values: timing is the DayTimingState key ("on_time", "overdue", "early"), plannedReadDate an ISO date the web formats
 * in its locale, passages the day's books and chapters for its reading label, and cta null while the study's plan loads.
 */
class JsDayReadingCompleteState internal constructor(
    val timing: String,
    val plannedReadDate: String?,
    val passages: Array<JsPassage>,
    val chapterCount: Int,
    val cta: JsStudyCta?,
)

/*
 * Why: kind is "free_with_quota" (remaining of limit free analyses left), "free_exhausted" (limit used up, with a
 * rewarded video offered or not) or "pro". The numbers are 0 where the kind has none.
 */
class JsStudyCta internal constructor(
    val kind: String,
    val remaining: Int,
    val limit: Int,
    val isRewardedUnlockOffered: Boolean,
)

/*
 * Why: the sheet shown when the last chapter of a plan day is read, a dialog route. React reaches its ViewModel through
 * this presenter, which maps its state to exported types and clears its ViewModelHolder on dispose(). The ViewModel
 * opens the study, the login warning, the rewarded unlock or the paywall through the shared back stack itself.
 */
class DayReadingCompletePresenter(
    route: JsDayReadingCompleteRoute,
) {
    private val holder = ViewModelHolder(DayReadingCompleteViewModel::class) {
        KoinPlatform.getKoin().get { parametersOf(route.route) }
    }

    // Why: null while the day loads.
    fun observeState(onChange: (JsDayReadingCompleteState?) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state -> onChange(state.toJs()) }
        return JsWatch(watch::cancel)
    }

    // Why: key is the DayReadingCompleteMessage key ("offline", "never_show_confirmation"), which the web translates.
    fun observeMessage(onMessage: (String) -> Unit): JsWatch {
        val watch = holder.viewModel.actionWatcher.observe { action ->
            when (action) {
                is DayReadingCompleteUiAction.ShowSnackBar -> onMessage(action.message.name.lowercase())
            }
        }
        return JsWatch(watch::cancel)
    }

    // Why: readingLabel is the day's passages as the web writes them ("Genesis 1-3, Mark 1"), which the study is named by.
    fun handleCtaClick(readingLabel: String) {
        send(DayReadingCompleteUiEvent.OnCtaClick(readingLabel))
    }

    fun handleDismiss() {
        send(DayReadingCompleteUiEvent.OnDismiss)
    }

    fun handleNeverShowAgain() {
        send(DayReadingCompleteUiEvent.OnNeverShowAgainClick)
    }

    fun dispose() {
        holder.clear()
    }

    private fun send(event: DayReadingCompleteUiEvent) {
        holder.viewModel.onEvent(event)
    }
}
