package com.quare.bibleplanner.feature.read.presentation.model

import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.feature.read.domain.model.ReaderSettingsModel

data class ReadUiState(
    val header: ReadHeaderUiModel,
    val content: ReadContentUiState,
    val settings: ReaderSettingsModel,
    val isLoadingPreviousChapter: Boolean,
    val isLoadingNextChapter: Boolean,
    val dayCompletionBanner: PlanDayLocationModel?,
    val verseFocus: VerseFocusUiModel?,
    val isOpeningChapterStudy: Boolean,
    val isChapterStudyBeside: Boolean,
    val chapterStudyBadge: ReadChapterStudyBadgeUiModel?,
    // Why: one per chapter on screen whose badge is known, so in vertical reading each study entry keeps its own.
    val chapterStudyBadges: List<ReadChapterStudyBadgeUiModel>,
)
