package com.quare.bibleplanner.feature.read.presentation.listening.model

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningWordTargetModel

enum class ListeningWordTarget {
    CHAPTER_BOOK,
    CHAPTER_NUMBER,
    HEADING,
    VERSE,
}

/*
 * Why: the word being read, as plain offsets SwiftUI can use: an IntRange reaches Swift as a boxed progression.
 * Offsets count UTF-16 units of the verse or heading text, from start to endExclusive; the chapter's book and
 * number are read whole, so they carry no offsets.
 */
data class ListeningWordSpanUiModel(
    val target: ListeningWordTarget,
    val start: Int,
    val endExclusive: Int,
)

internal fun ListeningWordTargetModel.toSpan(): ListeningWordSpanUiModel = when (this) {
    ListeningWordTargetModel.ChapterBook -> ListeningWordSpanUiModel(
        target = ListeningWordTarget.CHAPTER_BOOK,
        start = 0,
        endExclusive = 0,
    )

    ListeningWordTargetModel.ChapterNumber -> ListeningWordSpanUiModel(
        target = ListeningWordTarget.CHAPTER_NUMBER,
        start = 0,
        endExclusive = 0,
    )

    is ListeningWordTargetModel.Heading -> ListeningWordSpanUiModel(
        target = ListeningWordTarget.HEADING,
        start = range.first,
        endExclusive = range.last + 1,
    )

    is ListeningWordTargetModel.Verse -> ListeningWordSpanUiModel(
        target = ListeningWordTarget.VERSE,
        start = range.first,
        endExclusive = range.last + 1,
    )
}
