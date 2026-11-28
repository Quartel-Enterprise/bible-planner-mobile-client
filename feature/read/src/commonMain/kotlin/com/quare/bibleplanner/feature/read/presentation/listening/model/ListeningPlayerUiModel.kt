package com.quare.bibleplanner.feature.read.presentation.listening.model

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningStatusModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningWordTargetModel
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.feature.read.presentation.listening.toClockText
import kotlin.time.Duration

data class ListeningPlayerUiModel(
    val chapter: ChapterLocationModel,
    val verseNumber: Int?,
    val verseText: String?,
    val spokenWord: ListeningWordTargetModel?,
    val hasWordTimings: Boolean,
    val verseIndex: Int,
    val verseCount: Int,
    val status: ListeningStatusModel,
    val progress: Float,
    val elapsed: Duration,
    val remaining: Duration,
    val total: Duration,
    val bibleVersionId: String,
    val versionAbbreviation: String,
    val dayProgress: ListeningDayProgressUiModel?,
    val lockedChapter: ChapterLocationModel?,
) {
    // Why: a Duration reaches Swift as its encoded Long, so SwiftUI reads the times as the text Compose shows.
    val elapsedClockText: String
        get() = elapsed.toClockText()

    val remainingClockText: String
        get() = remaining.toClockText()

    val totalClockText: String
        get() = total.toClockText()

    val spokenWordSpan: ListeningWordSpanUiModel?
        get() = spokenWord?.toSpan()
}
