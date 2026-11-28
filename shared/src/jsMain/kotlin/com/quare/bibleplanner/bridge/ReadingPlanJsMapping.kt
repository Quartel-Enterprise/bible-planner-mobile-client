package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.feature.readingplan.domain.model.PlanDayRef
import com.quare.bibleplanner.feature.readingplan.domain.model.PlanMode
import com.quare.bibleplanner.feature.readingplan.domain.model.PlanMotivationMessage
import com.quare.bibleplanner.feature.readingplan.domain.model.PlanMotivationMessage.DaySituation
import com.quare.bibleplanner.feature.readingplan.domain.model.PlanMotivationMessage.Milestone
import com.quare.bibleplanner.feature.readingplan.domain.model.PlanMotivationMessage.OverallProgress
import com.quare.bibleplanner.feature.readingplan.domain.model.PlanMotivationMessage.Streak
import com.quare.bibleplanner.feature.readingplan.domain.model.PlanStatus
import com.quare.bibleplanner.feature.readingplan.presentation.content.ReadingPlanListItem
import com.quare.bibleplanner.feature.readingplan.presentation.content.buildReadingPlanWeekItems
import com.quare.bibleplanner.feature.readingplan.presentation.model.DayPlanPresentationModel
import com.quare.bibleplanner.feature.readingplan.presentation.model.ReadingPlanUiAction
import com.quare.bibleplanner.feature.readingplan.presentation.model.ReadingPlanUiState
import com.quare.bibleplanner.feature.readingplan.presentation.model.WeekGroup
import com.quare.bibleplanner.feature.readingplan.presentation.model.WeekPlanPresentationModel

/*
 * Why: the mapping of ReadingPlanPresenter lives in a file that isn't @JsExport, so its helpers stay out of the
 * library's exports (and their names can't clash there).
 */
internal fun ReadingPlanUiState.toJs(): JsReadingPlanState = JsReadingPlanState(
    plan = selectedReadingPlan.toJsKey(),
    loaded = (this as? ReadingPlanUiState.Loaded)?.toJsLoaded(),
    scrollToWeekNumber = scrollToWeekNumber,
    scrollToWeekIsAutomatic = scrollToWeekIsAutomatic,
)

private fun ReadingPlanUiState.Loaded.toJsLoaded(): JsReadingPlanLoaded = JsReadingPlanLoaded(
    progress = progress.toDouble(),
    readDaysCount = readDaysCount,
    totalDaysCount = totalDaysCount,
    motivation = motivationMessage.toJs(),
    status = planStatus.toJs(),
    sections = toJsSections(),
    flashTargetGlobalIndex = flashTargetGlobalIndex,
)

private fun ReadingPlanUiState.Loaded.toJsSections(): Array<JsWeekSection> {
    val sections = mutableListOf<JsWeekSection>()
    var group: WeekGroup? = null
    val weeks = mutableListOf<JsWeek>()
    var totalWeeks: Int? = null

    fun closeSection() {
        val current = group ?: return
        sections += JsWeekSection(
            group = current.toJsKey(),
            weeks = weeks.toTypedArray(),
            totalWeeks = totalWeeks,
            isExpanded = when (current) {
                WeekGroup.Current -> true
                WeekGroup.Upcoming -> upcomingExpanded
                WeekGroup.Completed -> completedExpanded
            },
        )
        weeks.clear()
        totalWeeks = null
    }

    buildReadingPlanWeekItems(this).forEach { item ->
        when (item) {
            is ReadingPlanListItem.SectionHeader -> {
                closeSection()
                group = item.group
            }

            is ReadingPlanListItem.Week -> weeks += item.week.toJs()

            is ReadingPlanListItem.ShowMore -> totalWeeks = item.totalWeeks
        }
    }
    closeSection()
    return sections.toTypedArray()
}

private fun WeekPlanPresentationModel.toJs(): JsWeek = JsWeek(
    number = weekPlan.number,
    readDaysCount = readDaysCount,
    totalDays = totalDays,
    isExpanded = isExpanded,
    days = dayPlans.map { it.toJs() }.toTypedArray(),
)

private fun DayPlanPresentationModel.toJs(): JsPlanDay = JsPlanDay(
    number = day.number,
    globalIndex = globalDayIndex,
    isRead = day.isRead,
    isToday = day.isToday,
    isOverdue = isOverdue,
    isActive = isActive,
    isAccented = isAccented,
    shouldShowYear = shouldShowYear,
    plannedReadDate = day.plannedReadDate?.toString(),
    passages = day.passages.toJs(),
)

private fun PlanStatus.toJs(): JsPlanStatus = JsPlanStatus(
    mode = when (mode) {
        PlanMode.New -> "new"
        PlanMode.OnTrack -> "on_track"
        PlanMode.CaughtUp -> "caught_up"
        PlanMode.Ahead -> "ahead"
        PlanMode.Behind -> "behind"
        PlanMode.Done -> "done"
    },
    nextDay = nextDay?.toJs(),
    todayDay = todayDay?.toJs(),
    totalDays = totalDays,
    shownStreakDays = shownStreakDays,
    daysAhead = daysAhead,
    daysBehind = daysBehind,
    daysSinceLastRead = daysSinceLastRead,
)

private fun PlanDayRef.toJs(): JsPlanDayRef = JsPlanDayRef(
    weekNumber = weekNumber,
    dayNumber = dayNumber,
    globalIndex = globalIndex,
    passages = passages.toJs(),
    plannedReadDate = plannedReadDate?.toString(),
)

private fun List<PassageModel>.toJs(): Array<JsPassage> = map { passage ->
    JsPassage(
        bookId = passage.bookId.name,
        chapterRanges = passage.chapterRanges,
    )
}.toTypedArray()

private fun PlanMotivationMessage.toJs(): JsPlanMotivation = JsPlanMotivation(
    key = toMotivationKey(),
    bookId = when (this) {
        is Milestone.OnlyOneBookLeft -> bookId.name
        is Milestone.BookCompleted -> bookId.name
        else -> null
    },
)

private fun PlanMotivationMessage.toMotivationKey(): String = when (this) {
    OverallProgress.Zero -> "overall_zero"
    OverallProgress.EarlyStart -> "overall_early_start"
    OverallProgress.BuildingSolid -> "overall_building_solid"
    OverallProgress.ApproachingThird -> "overall_approaching_third"
    OverallProgress.PastThirty -> "overall_past_thirty"
    OverallProgress.Halfway -> "overall_halfway"
    OverallProgress.MoreThanHalf -> "overall_more_than_half"
    OverallProgress.ThreeQuarters -> "overall_three_quarters"
    OverallProgress.FinalStretch -> "overall_final_stretch"
    OverallProgress.AlmostThere -> "overall_almost_there"
    OverallProgress.Completed -> "overall_completed"
    Streak.Day1 -> "streak_1"
    Streak.Day3 -> "streak_3"
    Streak.Day7 -> "streak_7"
    Streak.Day14 -> "streak_14"
    Streak.Day30 -> "streak_30"
    Streak.Day100 -> "streak_100"
    DaySituation.NotStarted -> "day_not_started"
    DaySituation.Started -> "day_started"
    DaySituation.Completed -> "day_completed"
    DaySituation.OneOverdue -> "day_one_overdue"
    DaySituation.MultipleOverdue -> "day_multiple_overdue"
    Milestone.EnteredNewTestament -> "milestone_entered_new_testament"
    Milestone.FirstBookCompleted -> "milestone_first_book_completed"
    is Milestone.OnlyOneBookLeft -> "milestone_only_one_left"
    is Milestone.BookCompleted -> "milestone_book_completed"
}

internal fun ReadingPlanUiAction.toJs(): JsReadingPlanAction = when (this) {
    ReadingPlanUiAction.ShowNoProgressToDelete -> JsReadingPlanAction(
        key = "no_progress_to_delete",
        url = null,
    )

    is ReadingPlanUiAction.OpenLink -> JsReadingPlanAction(
        key = "open_link",
        url = url,
    )
}

internal fun ReadingPlanType.toJsKey(): String = when (this) {
    ReadingPlanType.CHRONOLOGICAL -> "chronological"
    ReadingPlanType.BOOKS -> "books"
}

private fun WeekGroup.toJsKey(): String = when (this) {
    WeekGroup.Current -> "current"
    WeekGroup.Upcoming -> "upcoming"
    WeekGroup.Completed -> "completed"
}
