@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.books.util.getReadingLabel
import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.model.route.DayNavRoute
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.core.utils.suspendRunCatching
import com.quare.bibleplanner.feature.day.presentation.model.DayUiAction
import com.quare.bibleplanner.feature.day.presentation.model.DayUiEvent
import com.quare.bibleplanner.feature.day.presentation.model.DayUiState
import com.quare.bibleplanner.feature.day.presentation.viewmodel.DayViewModel
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyUiAction
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyUiEvent
import com.quare.bibleplanner.feature.daystudy.presentation.viewmodel.DayStudyViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.koin.core.parameter.parametersOf
import org.koin.mp.KoinPlatform

/*
 * Why: TypeScript can't use the sealed DayUiState, a Map keyed by Pair, a LocalDate or a Long, so the day crosses as
 * plain values: dayIndex is the day's number in the whole plan, plannedReadDate an ISO date ("2026-01-31"), readDate
 * the completed date and time in the device's time zone ("2026-01-31T07:05", null until the day is read), and notes
 * the stored notes, or the ones the user typed and the ViewModel hasn't saved yet.
 */
class JsDayLoaded internal constructor(
    val dayIndex: Int,
    val weekNumber: Int,
    val dayNumber: Int,
    val isRead: Boolean,
    val plannedReadDate: String?,
    val readDate: String?,
    val completedPassagesCount: Int,
    val totalPassagesCount: Int,
    val notes: String,
    val passageRows: Array<JsDayPassageRow>,
    val datePicker: JsDayDatePicker,
)

/*
 * Why: one chapter of the day, or a whole book when chapterNumber is null; bookId is the BookId name, which the names
 * of loadBookNames() are keyed by. The screen sends a row's events by its index in passageRows.
 */
class JsDayPassageRow internal constructor(
    val bookId: String,
    val chapterNumber: Int?,
    val startVerse: Int?,
    val endVerse: Int?,
    val isRead: Boolean,
)

/*
 * Why: the completed date editor. visiblePicker is "date" or "time" while the ViewModel shows it, and null when it is
 * closed; initialDate (an ISO date) with initialHour and initialMinute is the date it starts from, and
 * latestSelectableDate the last day it accepts.
 */
class JsDayDatePicker internal constructor(
    val visiblePicker: String?,
    val initialDate: String,
    val initialHour: Int,
    val initialMinute: Int,
    val latestSelectableDate: String,
)

/*
 * Why: the day study's card on the day, in the keys the study screens' hero uses: hero is null while the card loads,
 * and holds its badge, the line under the title and its button once it has. isGenerating is true while the study is
 * being written (currentPhaseIndex says which phase), when the card's click opens the study to follow it.
 */
class JsDayStudyCard internal constructor(
    val hero: JsStudyHero?,
    val isGenerating: Boolean,
    val currentPhaseIndex: Int,
)

/*
 * Why: a snackbar of the shared screen. key is "failed_to_toggle_chapter" or "nothing_to_delete", which the web
 * translates, or "text" for a message the ViewModel already wrote, in text.
 */
class JsDayMessage internal constructor(
    val key: String,
    val text: String?,
)

/*
 * Why: the JS analogue of NativeViewModels.createDay(route): React reaches the day's ViewModel through this presenter,
 * which maps its state to exported types and clears its ViewModelHolder on dispose(), saving notes still waiting for
 * their debounce. The ViewModel navigates through the shared back stack (the reader, the chat, the daily study, the
 * delete notes dialog), which NavigationPresenter draws. The web never reports a wide layout, so the daily study opens
 * from its card as on the one-column SwiftUI screen. The card has the ViewModel the other UIs give it
 * (DayStudyViewModel), which this presenter starts with the day's passages once the day loads, as DayStudySection
 * does: its navigation actions become the day's own events here, and its notices arrive through observeStudyMessage.
 */
class DayPresenter(
    route: JsDayRoute,
) {
    private val holder = ViewModelHolder(DayViewModel::class) {
        KoinPlatform.getKoin().get { parametersOf(route.route) }
    }

    private val studyHolder = ViewModelHolder(DayStudyViewModel::class) {
        KoinPlatform.getKoin().get()
    }

    private val scope = MainScope()
    private var studyPassages: List<PassageModel>? = null
    private var studyRoute: DayNavRoute? = null
    private var studyStartJob: Job? = null

    private val loadedState: DayUiState.Loaded?
        get() = holder.viewModel.uiState.value as? DayUiState.Loaded

    init {
        holder.viewModel.stateWatcher.observe { state ->
            (state as? DayUiState.Loaded)?.let(::startStudyCard)
        }
        studyHolder.viewModel.actionWatcher.observe { action ->
            when (action) {
                DayStudyUiAction.NavigateToStudy -> send(DayUiEvent.OnDayStudyNavigate)

                DayStudyUiAction.NavigateToPaywall -> send(DayUiEvent.OnDayStudySubscribeClick)

                DayStudyUiAction.NavigateToLoginWarning -> send(DayUiEvent.OnDayStudyLoginRequired)

                DayStudyUiAction.ShowOffline,
                is DayStudyUiAction.ShowWaitForGenerations,
                -> Unit
            }
        }
    }

    // Why: null while the day loads.
    fun observeState(onChange: (JsDayLoaded?) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state -> onChange(state.toJs()) }
        return JsWatch(watch::cancel)
    }

    fun observeMessage(onMessage: (JsDayMessage) -> Unit): JsWatch {
        val watch = holder.viewModel.actionWatcher.observe { action ->
            action.toJsMessage()?.let(onMessage)
        }
        return JsWatch(watch::cancel)
    }

    // Why: the free notes limit takes the focus away from the notes before it opens its warning.
    fun observeClearFocus(onClearFocus: () -> Unit): JsWatch {
        val watch = holder.viewModel.actionWatcher.observe { action ->
            if (action == DayUiAction.ClearFocus) onClearFocus()
        }
        return JsWatch(watch::cancel)
    }

    // Why: a row index the state doesn't have (a stale render) is ignored, here and below.
    fun handlePassageReadToggle(rowIndex: Int) {
        val row = findPassageRow(rowIndex) ?: return
        send(DayUiEvent.OnChapterCheckboxClick(row.toggleStrategy))
    }

    fun handlePassageClick(rowIndex: Int) {
        val row = findPassageRow(rowIndex) ?: return
        send(DayUiEvent.OnChapterClick(row.clickStrategy))
    }

    fun handleDayReadToggle() {
        send(DayUiEvent.OnDayReadToggle)
    }

    fun handleEditDateClick() {
        send(DayUiEvent.OnEditDateClick)
    }

    fun handleDismissPicker() {
        send(DayUiEvent.OnDismissPicker)
    }

    /*
     * Why: the web edits the date and the time in one form, so it sends the ViewModel's two steps together. date is an
     * ISO date; a malformed one, a day after the latest selectable one or a time out of range changes nothing.
     */
    fun handleEditReadDate(
        date: String,
        hour: Int,
        minute: Int,
    ) {
        val loaded = loadedState ?: return
        val utcDateMillis = date.toLocalDateOrNull()?.toUtcMillis() ?: return
        if (!loaded.datePickerUiState.selectableDates.isSelectableDate(utcDateMillis)) return
        if (hour !in 0..23 || minute !in 0..59) return
        send(DayUiEvent.OnDateSelected(utcDateMillis))
        send(
            DayUiEvent.OnEditReadDate(
                hour = hour,
                minute = minute,
            ),
        )
    }

    fun handleNotesChange(notes: String) {
        send(DayUiEvent.OnNotesChanged(notes))
    }

    fun handleNotesFocus() {
        send(DayUiEvent.OnNotesFocus)
    }

    fun handleNotesClear() {
        send(DayUiEvent.OnNotesClear)
    }

    fun handleBackClick() {
        send(DayUiEvent.OnBackClick)
    }

    fun handleAskAiClick() {
        send(DayUiEvent.OnAskAiClick)
    }

    fun observeStudyCard(onChange: (JsDayStudyCard) -> Unit): JsWatch {
        val watch = studyHolder.viewModel.stateWatcher.observe { state -> onChange(state.toJs()) }
        return JsWatch(watch::cancel)
    }

    // Why: the card's notices: a generation that can't start offline, or that waits for the ones using the quota.
    fun observeStudyMessage(onMessage: (JsStudyMessage) -> Unit): JsWatch {
        val watch = studyHolder.viewModel.actionWatcher.observe { action ->
            action.toJsMessage()?.let(onMessage)
        }
        return JsWatch(watch::cancel)
    }

    // Why: the ViewModel decides what the click does: generate, open, unlock, subscribe or ask to log in.
    fun handleStudyCardClick() {
        studyHolder.viewModel.onEvent(DayStudyUiEvent.OnCardClick)
    }

    fun dispose() {
        scope.cancel()
        studyHolder.clear()
        holder.clear()
    }

    /*
     * Why: the day's state also changes with the notes and the dates, so the card starts again only for other passages
     * (their read marks included) or another route, as DayStudySection's effect does, dropping a start still on its
     * way. A label that can't be read, or comes empty, leaves the card loading and lets the next day state try again:
     * a study is never generated without its label.
     */
    private fun startStudyCard(loaded: DayUiState.Loaded) {
        val passages = loaded.day.passages
        val route = loaded.dayRoute
        if (passages == studyPassages && route == studyRoute) return
        studyPassages = passages
        studyRoute = route
        studyStartJob?.cancel()
        studyStartJob = scope.launch {
            val label = suspendRunCatching { passages.getReadingLabel() }
                .onFailure { exception ->
                    console.error("Could not read the day study's label from the shared resources", exception)
                }.getOrDefault("")
            if (label.isEmpty()) {
                studyPassages = null
                studyRoute = null
                return@launch
            }
            studyHolder.viewModel.onEvent(
                DayStudyUiEvent.OnStart(
                    passages = passages,
                    dayRoute = route,
                    label = label,
                ),
            )
        }
    }
}
