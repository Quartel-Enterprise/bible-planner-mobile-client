package com.quare.bibleplanner.feature.read.presentation.model

// Why: the visible chapter's badge is the one the reader prefetches for; shown has it for every chapter on screen.
data class ReadChapterStudyBadgesUiModel(
    val visible: ReadChapterStudyBadgeUiModel?,
    val shown: List<ReadChapterStudyBadgeUiModel>,
) {
    companion object {
        val NONE = ReadChapterStudyBadgesUiModel(
            visible = null,
            shown = emptyList(),
        )
    }
}
