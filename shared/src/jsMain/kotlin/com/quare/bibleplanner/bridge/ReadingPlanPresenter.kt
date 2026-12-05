@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.readingplan.presentation.model.ReadingPlanUiEvent
import com.quare.bibleplanner.feature.readingplan.presentation.viewmodel.ReadingPlanViewModel
import org.koin.mp.KoinPlatform

/*
 * Why: TypeScript can't use the sealed ReadingPlanUiState, a Kotlin List, a LocalDate or an enum, so the reading plan
 * crosses as plain values: plan is "chronological" or "books", loaded is null while the plan loads, and
 * scrollToWeekNumber and flashTargetGlobalIndex are 0 when there is nothing to scroll to or flash.
 */
class JsReadingPlanState internal constructor(
    val plan: String,
    val loaded: JsReadingPlanLoaded?,
    val scrollToWeekNumber: Int,
    val scrollToWeekIsAutomatic: Boolean,
)

// Why: progress is the whole Bible's read share from 0 to 100, as the ViewModel computes it.
class JsReadingPlanLoaded internal constructor(
    val progress: Double,
    val readDaysCount: Int,
    val totalDaysCount: Int,
    val motivation: JsPlanMotivation,
    val status: JsPlanStatus,
    val sections: Array<JsWeekSection>,
    val flashTargetGlobalIndex: Int,
)

/*
 * Why: key names the message ("overall_zero", "streak_7", "day_one_overdue", "milestone_book_completed"...), and
 * bookId is the book of the two milestones that name one.
 */
class JsPlanMotivation internal constructor(
    val key: String,
    val bookId: String?,
)

// Why: mode is "new", "on_track", "caught_up", "ahead", "behind" or "done".
class JsPlanStatus internal constructor(
    val mode: String,
    val nextDay: JsPlanDayRef?,
    val todayDay: JsPlanDayRef?,
    val totalDays: Int,
    val shownStreakDays: Int,
    val daysAhead: Int,
    val daysBehind: Int,
    val daysSinceLastRead: Int?,
)

// Why: plannedReadDate is an ISO date ("2026-01-31"), which the web formats in its own locale.
class JsPlanDayRef internal constructor(
    val weekNumber: Int,
    val dayNumber: Int,
    val globalIndex: Int,
    val passages: Array<JsPassage>,
    val plannedReadDate: String?,
)

// Why: bookId is the BookId name, which the book names of loadBookNames() are keyed by.
class JsPassage internal constructor(
    val bookId: String,
    val chapterRanges: String?,
)

/*
 * Why: one group of weeks as every UI shows it, built by the shared buildReadingPlanWeekItems so the grouping and the
 * collapsed limit stay the same: group is "current", "upcoming" or "completed", and totalWeeks is set only when the
 * group has more weeks than it shows collapsed, so it gets a show more or less button.
 */
class JsWeekSection internal constructor(
    val group: String,
    val weeks: Array<JsWeek>,
    val totalWeeks: Int?,
    val isExpanded: Boolean,
)

class JsWeek internal constructor(
    val number: Int,
    val readDaysCount: Int,
    val totalDays: Int,
    val isExpanded: Boolean,
    val days: Array<JsPlanDay>,
)

class JsPlanDay internal constructor(
    val number: Int,
    val globalIndex: Int,
    val isRead: Boolean,
    val isToday: Boolean,
    val isOverdue: Boolean,
    val isActive: Boolean,
    val isAccented: Boolean,
    val shouldShowYear: Boolean,
    val plannedReadDate: String?,
    val passages: Array<JsPassage>,
)

/*
 * Why: the JS analogue of NativeViewModels.createReadingPlan(): React reaches the reading plan's ViewModel through
 * this presenter, which maps its state to exported types and clears its ViewModelHolder on dispose(). Only the events
 * the web screen sends have a method. Opening a day navigates through the shared back stack, which NavigationPresenter
 * draws.
 */
class ReadingPlanPresenter {
    private val holder = ViewModelHolder(ReadingPlanViewModel::class) { KoinPlatform.getKoin().get() }

    fun observeState(onChange: (JsReadingPlanState) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state -> onChange(state.toJs()) }
        return JsWatch(watch::cancel)
    }

    // Why: an unknown key is ignored rather than guessed, so a typo in TypeScript can't switch the plan.
    fun handlePlanClick(plan: String) {
        val type = ReadingPlanType.entries.find { it.toJsKey() == plan } ?: return
        send(ReadingPlanUiEvent.OnPlanClick(type))
    }

    fun handleWeekExpandClick(weekNumber: Int) {
        send(ReadingPlanUiEvent.OnWeekExpandClick(weekNumber))
    }

    fun handleDayReadClick(
        weekNumber: Int,
        dayNumber: Int,
    ) {
        send(
            ReadingPlanUiEvent.OnDayReadClick(
                dayNumber = dayNumber,
                weekNumber = weekNumber,
            ),
        )
    }

    fun handleDayClick(
        weekNumber: Int,
        dayNumber: Int,
    ) {
        send(
            ReadingPlanUiEvent.OnDayClick(
                dayNumber = dayNumber,
                weekNumber = weekNumber,
            ),
        )
    }

    /*
     * Why: the hero of a plan that is behind opens the reader on the day's first unread chapter, as on the other UIs;
     * the ViewModel opens the day instead when it finds no chapter to resume.
     */
    fun handleResumeReadingClick(
        weekNumber: Int,
        dayNumber: Int,
    ) {
        send(
            ReadingPlanUiEvent.OnResumeReadingClick(
                dayNumber = dayNumber,
                weekNumber = weekNumber,
            ),
        )
    }

    fun handleToggleUpcomingExpanded() {
        send(ReadingPlanUiEvent.OnToggleUpcomingExpanded)
    }

    fun handleToggleCompletedExpanded() {
        send(ReadingPlanUiEvent.OnToggleCompletedExpanded)
    }

    fun handleSkipToTodayClick() {
        send(ReadingPlanUiEvent.OnSkipToTodayClick)
    }

    fun handleScrollToWeekCompleted() {
        send(ReadingPlanUiEvent.OnScrollToWeekCompleted)
    }

    fun handleFlashCompleted() {
        send(ReadingPlanUiEvent.OnFlashCompleted)
    }

    fun dispose() {
        holder.clear()
    }

    private fun send(event: ReadingPlanUiEvent) {
        holder.viewModel.onEvent(event)
    }
}
