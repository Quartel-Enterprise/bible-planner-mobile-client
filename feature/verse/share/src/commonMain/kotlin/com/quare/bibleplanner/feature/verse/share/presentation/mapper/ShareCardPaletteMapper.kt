package com.quare.bibleplanner.feature.verse.share.presentation.mapper

import androidx.compose.ui.graphics.Color
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareCardBackgroundUiModel
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareCardCustomColor
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareCardPalette

internal fun ShareCardBackgroundUiModel.toPalette(): ShareCardPalette {
    val colors = toColors()
    return ShareCardPalette(
        startColor = Color(colors.startArgb),
        endColor = Color(colors.endArgb),
        textColor = Color(colors.textArgb),
        subtitleColor = Color(colors.subtitleArgb),
    )
}

internal fun ShareCardCustomColor.toSwatchColor(): Color = Color(toSwatchArgb())
