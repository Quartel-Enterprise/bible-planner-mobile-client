package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.daystudy.domain.model.DayStudyModel
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyCardMode
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyCardUiModel
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyGenerationError
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyRouteUiAction
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyRouteUiState
import software.quare.loadable.isLoading
import software.quare.loadable.valueOrNull

/*
 * Why: the mapping of DayStudyPresenter lives in a file that isn't @JsExport, so its helpers stay out of the library's
 * exports (and their names can't clash there).
 */
internal fun DayStudyRouteUiState.toJs(): JsDayStudyState {
    val loadedCard = card.valueOrNull()
    return JsDayStudyState(
        passageLabel = passageLabel,
        content = when {
            generation != null -> "generating"
            openStudy != null -> "loaded"
            generationError != null -> "failed"
            loadedCard != null -> "hero"
            else -> "loading"
        },
        hero = loadedCard?.toJs(isStarting = isOpeningStudy),
        currentPhaseIndex = generation?.currentPhaseIndex ?: 0,
        isOffline = generationError == DayStudyGenerationError.OFFLINE,
        study = openStudy?.toJs(),
        /*
         * Why: DayStudyPane's condition, which opens a study generated earlier, plus no open in flight: the ViewModel
         * drops a click while one runs, so this turns true again once it ends and React's effect retries.
         */
        shouldAutoOpen = !isOpeningStudy &&
            openStudy == null &&
            generation == null &&
            generationError == null &&
            loadedCard?.mode == DayStudyCardMode.VIEW,
    )
}

internal fun DayStudyRouteUiAction.toJs(): JsStudyMessage = when (this) {
    DayStudyRouteUiAction.ShowLimitReached -> JsStudyMessage(
        key = "limit_reached",
        count = 0,
    )

    is DayStudyRouteUiAction.ShowWaitForGenerations -> JsStudyMessage(
        key = "wait_for_generations",
        count = count,
    )
}

// Why: the same choices as DayStudyPane's hero and its CardBadge, which the web draws from these keys.
internal fun DayStudyCardUiModel.toJs(isStarting: Boolean): JsStudyHero {
    val isLocked = mode == DayStudyCardMode.LOCKED
    val remainingFree = quota.valueOrNull()?.remainingFree ?: 0
    return JsStudyHero(
        isLocked = isLocked,
        badge = when {
            mode == null -> null
            mode == DayStudyCardMode.VIEW -> "generated"
            isPro || isLocked -> "pro"
            quota.isLoading() -> "loading"
            remainingFree > 0 -> "free"
            else -> null
        },
        freeLeft = remainingFree,
        subtitle = when (mode) {
            null, DayStudyCardMode.GENERATE -> if (isPro) "generate_pro" else "generate"
            DayStudyCardMode.VIEW -> "view"
            DayStudyCardMode.LOCKED -> "locked"
        },
        freeLimit = quota.valueOrNull()?.freeLimit ?: 0,
        button = when (mode) {
            null, DayStudyCardMode.GENERATE -> "generate"
            DayStudyCardMode.VIEW -> "view"
            DayStudyCardMode.LOCKED -> if (isRewardedUnlockOffered) "unlock" else "subscribe"
        },
        isStarting = isStarting,
    )
}

private fun DayStudyModel.toJs(): JsDayStudy = JsDayStudy(
    passageLabel = passageLabel,
    overview = overview,
    chapterSummaries = chapterSummaries
        .map { summary ->
            JsStudyTopic(
                title = summary.title,
                body = summary.body,
            )
        }.toTypedArray(),
    takeaways = takeaways.toTypedArray(),
    contextBody = context.body,
    facts = context.facts
        .map { fact ->
            JsStudyFact(
                label = fact.label,
                value = fact.value,
            )
        }.toTypedArray(),
    questions = commonQuestions
        .map { qa ->
            JsStudyTopic(
                title = qa.question,
                body = qa.answer,
            )
        }.toTypedArray(),
)
