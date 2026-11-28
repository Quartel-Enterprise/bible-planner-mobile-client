package com.quare.bibleplanner.feature.read.presentation.listening.player

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import com.quare.bibleplanner.feature.read.presentation.listening.toClockText
import kotlin.time.Duration

data class ListeningSleepTimerUiModel(
    val selectedOption: ListeningSleepTimerOption,
    val remaining: Duration?,
) {
    // Why: a Duration reaches Swift as its encoded Long, so SwiftUI reads the countdown as text.
    val remainingClockText: String?
        get() = remaining?.toClockText()
}
