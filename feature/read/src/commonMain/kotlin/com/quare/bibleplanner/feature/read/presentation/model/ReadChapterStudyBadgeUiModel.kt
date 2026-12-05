package com.quare.bibleplanner.feature.read.presentation.model

import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyBadgeModel
import com.quare.bibleplanner.core.model.book.ChapterLocationModel

// Why: vertical reading shows several chapters, each with its own study entry, and the badge is of one of them.
data class ReadChapterStudyBadgeUiModel(
    val chapter: ChapterLocationModel,
    val badge: ChapterStudyBadgeModel,
)
