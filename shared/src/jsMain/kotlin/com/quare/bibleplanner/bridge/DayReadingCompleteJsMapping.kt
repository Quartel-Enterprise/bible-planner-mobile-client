package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.feature.dayreadingcomplete.domain.model.StudyCtaState
import com.quare.bibleplanner.feature.dayreadingcomplete.presentation.model.DayReadingCompleteUiState
import software.quare.loadable.valueOrNull

/*
 * Why: the mapping of DayReadingCompletePresenter lives in a file that isn't @JsExport, so its helpers stay out of the
 * library's exports (and their names can't clash there).
 */
internal fun DayReadingCompleteUiState.toJs(): JsDayReadingCompleteState? = when (this) {
    DayReadingCompleteUiState.Loading -> null

    is DayReadingCompleteUiState.Loaded -> JsDayReadingCompleteState(
        timing = timing.name.lowercase(),
        plannedReadDate = plannedReadDate?.toString(),
        passages = passages.toJsPassages(),
        chapterCount = chapterCount,
        cta = ctaState.valueOrNull()?.toJs(),
    )
}

private fun StudyCtaState.toJs(): JsStudyCta = when (this) {
    is StudyCtaState.FreeWithQuota -> JsStudyCta(
        kind = "free_with_quota",
        remaining = remaining,
        limit = limit,
        isRewardedUnlockOffered = false,
    )

    is StudyCtaState.FreeExhausted -> JsStudyCta(
        kind = "free_exhausted",
        remaining = 0,
        limit = limit,
        isRewardedUnlockOffered = isRewardedUnlockOffered,
    )

    StudyCtaState.Pro -> JsStudyCta(
        kind = "pro",
        remaining = 0,
        limit = 0,
        isRewardedUnlockOffered = false,
    )
}
