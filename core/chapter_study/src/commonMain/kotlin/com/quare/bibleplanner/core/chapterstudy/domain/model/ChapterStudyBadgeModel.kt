package com.quare.bibleplanner.core.chapterstudy.domain.model

sealed interface ChapterStudyBadgeModel {
    data object Generated : ChapterStudyBadgeModel

    data object Pro : ChapterStudyBadgeModel

    data class Free(
        val remaining: Int,
    ) : ChapterStudyBadgeModel
}
