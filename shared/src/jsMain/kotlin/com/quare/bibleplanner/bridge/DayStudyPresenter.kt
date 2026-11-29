@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.model.route.DayStudyNavRoute
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyRouteUiEvent
import com.quare.bibleplanner.feature.daystudy.presentation.viewmodel.DayStudyRouteViewModel
import org.koin.core.parameter.parametersOf
import org.koin.mp.KoinPlatform

/*
 * Why: the day study's arguments, readingPlanType being the ReadingPlanType name ("CHRONOLOGICAL"). The presenter
 * takes this object back, so TypeScript never builds a route the ViewModel would fail to read.
 */
class JsDayStudyRoute internal constructor(
    internal val route: DayStudyNavRoute,
) {
    val weekNumber: Int get() = route.weekNumber
    val dayNumber: Int get() = route.dayNumber
    val readingPlanType: String get() = route.readingPlanType
}

/*
 * Why: TypeScript can't use a Loadable or the card's enums, so the day study crosses as plain values, in the order the
 * other UIs pick what to show: content is "generating" (currentPhaseIndex is the phase being worked on, its count once
 * every phase is done), "loaded" (study holds it), "failed" (isOffline says why), "hero" (hero holds the card) or
 * "loading". passageLabel is null until the day's passages load. shouldAutoOpen is true while an already generated
 * study waits to be opened, which the other UIs do on their own with the card's click.
 */
class JsDayStudyState internal constructor(
    val passageLabel: String?,
    val content: String,
    val hero: JsStudyHero?,
    val currentPhaseIndex: Int,
    val isOffline: Boolean,
    val study: JsDayStudy?,
    val shouldAutoOpen: Boolean,
)

class JsDayStudy internal constructor(
    val passageLabel: String,
    val overview: String,
    val chapterSummaries: Array<JsStudyTopic>,
    val takeaways: Array<String>,
    val contextBody: String,
    val facts: Array<JsStudyFact>,
    val questions: Array<JsStudyTopic>,
)

class JsStudyFact internal constructor(
    val label: String,
    val value: String,
)

/*
 * Why: the JS analogue of NativeViewModels.createDayStudy(route): React reaches the day study's ViewModel through this
 * presenter, which maps its state to exported types and clears its ViewModelHolder on dispose(). The ViewModel
 * navigates through the shared back stack (the chat, the login warning, the study unlock and the paywall), and its
 * notices arrive through observeMessage.
 */
class DayStudyPresenter(
    route: JsDayStudyRoute,
) {
    private val holder = ViewModelHolder(DayStudyRouteViewModel::class) {
        KoinPlatform.getKoin().get { parametersOf(route.route) }
    }

    fun observeState(onChange: (JsDayStudyState) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state -> onChange(state.toJs()) }
        return JsWatch(watch::cancel)
    }

    fun observeMessage(onMessage: (JsStudyMessage) -> Unit): JsWatch {
        val watch = holder.viewModel.actionWatcher.observe { action -> onMessage(action.toJs()) }
        return JsWatch(watch::cancel)
    }

    fun handleCardClick() {
        send(DayStudyRouteUiEvent.OnCardClick)
    }

    fun handleRetryClick() {
        send(DayStudyRouteUiEvent.OnRetryClick)
    }

    fun handleAskAiClick() {
        send(DayStudyRouteUiEvent.OnAskAiClick)
    }

    fun dispose() {
        holder.clear()
    }

    private fun send(event: DayStudyRouteUiEvent) {
        holder.viewModel.onEvent(event)
    }
}
