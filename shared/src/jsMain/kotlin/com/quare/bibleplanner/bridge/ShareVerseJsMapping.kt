package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareCardBackground
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareCardBackgroundUiModel
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareCardCustomColor
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareVerseUiAction
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareVerseUiState

/*
 * Why: the mapping of ShareVersePresenter lives in a file that isn't @JsExport, so its helpers stay out of the
 * library's exports (and their names can't clash there).
 */
private const val ARGB_HEX_LENGTH = 8
private const val ALPHA_HEX_LENGTH = 2
private const val ARGB_MASK = 0xFFFFFFFFL
private const val HEX_RADIX = 16

internal fun ShareVerseUiState.toJs(
    backgrounds: Array<JsShareCardBackground>,
    fonts: Array<String>,
    imageFileName: String,
): JsShareVerseState = JsShareVerseState(
    quote = quote,
    reference = reference,
    versionAbbreviation = versionAbbreviation,
    shareText = shareText,
    imageFileName = imageFileName,
    background = when (val selected = background) {
        is ShareCardBackgroundUiModel.Preset -> selected.background.name
        is ShareCardBackgroundUiModel.Custom -> "custom"
        is ShareCardBackgroundUiModel.Photo -> "photo"
    },
    backgrounds = backgrounds,
    customHue = customColor.hue,
    customLightness = customColor.lightness,
    customSaturation = ShareCardCustomColor.SATURATION.toDouble(),
    minCustomLightness = ShareCardCustomColor.MIN_LIGHTNESS,
    maxCustomLightness = ShareCardCustomColor.MAX_LIGHTNESS,
    isColorPickerOpen = isColorPickerOpen,
    font = font.name,
    fonts = fonts,
    isWatermarkShown = isWatermarkShown,
    streakDays = streakDays,
    isStreakShown = isStreakShown,
    isProUser = isProUser,
    isReady = isReady,
)

internal fun ShareCardBackground.toJs(): JsShareCardBackground = JsShareCardBackground(
    name = name,
    startColor = startArgb.toCssColor(),
    endColor = endArgb.toCssColor(),
    textColor = textArgb.toCssColor(),
    subtitleColor = subtitleArgb.toCssColor(),
)

internal fun ShareVerseUiAction.toJs(): JsShareVerseAction = when (this) {
    is ShareVerseUiAction.ShareText -> JsShareVerseAction(
        kind = "share_text",
        text = content.shareText,
        imageBytes = null,
        fileName = null,
    )

    is ShareVerseUiAction.ShareImage -> JsShareVerseAction(
        kind = "share_image",
        text = content.shareText,
        imageBytes = imageBytes,
        fileName = null,
    )

    is ShareVerseUiAction.SaveImage -> JsShareVerseAction(
        kind = "save_image",
        text = null,
        imageBytes = imageBytes,
        fileName = fileName,
    )

    ShareVerseUiAction.LaunchPhotoPicker -> JsShareVerseAction(
        kind = "launch_photo_picker",
        text = null,
        imageBytes = null,
        fileName = null,
    )

    ShareVerseUiAction.NotifyPhotoLoadFailed -> JsShareVerseAction(
        kind = "photo_load_failed",
        text = null,
        imageBytes = null,
        fileName = null,
    )
}

// Why: 0xAARRGGBB as CSS's #RRGGBBAA.
private fun Long.toCssColor(): String {
    val argb = (this and ARGB_MASK).toString(HEX_RADIX).padStart(ARGB_HEX_LENGTH, '0')
    return "#${argb.substring(ALPHA_HEX_LENGTH)}${argb.substring(0, ALPHA_HEX_LENGTH)}"
}
