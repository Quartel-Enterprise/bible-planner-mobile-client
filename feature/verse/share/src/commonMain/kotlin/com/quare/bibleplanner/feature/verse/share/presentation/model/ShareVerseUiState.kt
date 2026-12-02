package com.quare.bibleplanner.feature.verse.share.presentation.model

import com.quare.bibleplanner.core.model.font.ShareCardFont

data class ShareVerseUiState(
    val quote: String,
    val reference: String,
    val versionAbbreviation: String,
    // Why: the web shares the text from the click itself, so it needs the message before the ViewModel's action.
    val shareText: String,
    val background: ShareCardBackgroundUiModel,
    val customColor: ShareCardCustomColor,
    val isColorPickerOpen: Boolean,
    val font: ShareCardFont,
    val isWatermarkShown: Boolean,
    val streakDays: Int,
    val isStreakShown: Boolean,
    val isProUser: Boolean,
    val isReady: Boolean,
)
