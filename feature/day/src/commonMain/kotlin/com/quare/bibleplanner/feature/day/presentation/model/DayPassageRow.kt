package com.quare.bibleplanner.feature.day.presentation.model

import com.quare.bibleplanner.core.model.plan.ChapterModel
import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.feature.day.domain.model.ChapterClickStrategy
import com.quare.bibleplanner.feature.day.domain.model.UpdateReadStatusOfPassageStrategy

// Why: one row per chapter, or per whole book, built once here so every UI (Compose, SwiftUI) lists the same rows.
data class DayPassageRow(
    val passage: PassageModel,
    val chapter: ChapterModel?,
    val isRead: Boolean,
    val clickStrategy: ChapterClickStrategy,
    val toggleStrategy: UpdateReadStatusOfPassageStrategy,
)
