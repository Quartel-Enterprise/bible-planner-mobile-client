package com.quare.bibleplanner.feature.verse.share.presentation.mapper

import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareCardBackgroundUiModel
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareCardColors
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareCardCustomColor
import kotlin.math.max
import kotlin.math.min

private const val PERCENT = 100f
private const val FULL_TURN = 360
private const val CUSTOM_END_HUE_SHIFT = 12
private const val CUSTOM_END_DARKENING = 18
private const val CUSTOM_MIN_END_LIGHTNESS = 8
private const val CUSTOM_END_LIGHTENING = 8
private const val CUSTOM_MAX_END_LIGHTNESS = 90
private const val DARK_TEXT_FROM_LIGHTNESS = 62
private const val DARK_TEXT_SATURATION = 0.35f
private const val DARK_TEXT_LIGHTNESS = 0.16f
private const val LIGHT_SUBTITLE_ALPHA = 0.72f
private const val DARK_SUBTITLE_ALPHA = 0.65f
private const val WHITE_ARGB = 0xFFFFFFFF
private const val PHOTO_SCRIM_TOP_ARGB = 0x33000000L
private const val PHOTO_SCRIM_BOTTOM_ARGB = 0xA6000000L
private const val RGB_MASK = 0xFFFFFFL
private const val CHANNEL_MAX = 255f
private const val ROUNDING = 0.5f
private const val ALPHA_SHIFT = 24
private const val RED_SHIFT = 16
private const val GREEN_SHIFT = 8
private const val HUE_SECTOR_DEGREES = 30f
private const val HUE_SECTORS = 12f
private const val RED_OFFSET = 0f
private const val GREEN_OFFSET = 8f
private const val BLUE_OFFSET = 4f
private const val SECTOR_RISE_END = 3f
private const val SECTOR_FALL_START = 9f

fun ShareCardBackgroundUiModel.toColors(): ShareCardColors = when (this) {
    is ShareCardBackgroundUiModel.Preset -> ShareCardColors(
        startArgb = background.startArgb,
        endArgb = background.endArgb,
        textArgb = background.textArgb,
        subtitleArgb = background.subtitleArgb,
    )

    is ShareCardBackgroundUiModel.Custom -> color.toColors()

    // Why: the gradient is drawn over the photo as a scrim, so white text reads on any picture.
    is ShareCardBackgroundUiModel.Photo -> ShareCardColors(
        startArgb = PHOTO_SCRIM_TOP_ARGB,
        endArgb = PHOTO_SCRIM_BOTTOM_ARGB,
        textArgb = WHITE_ARGB,
        subtitleArgb = WHITE_ARGB.withAlpha(LIGHT_SUBTITLE_ALPHA),
    )
}

fun ShareCardCustomColor.toSwatchArgb(): Long = createHslArgb(
    hue = hue,
    saturation = ShareCardCustomColor.SATURATION,
    lightness = lightness / PERCENT,
)

/*
 * Why: dark text sits on light colors, so their gradient turns lighter instead of darker, or the
 * reference and mark at the darker end would lose contrast.
 */
private fun ShareCardCustomColor.toColors(): ShareCardColors {
    val hasDarkText = lightness >= DARK_TEXT_FROM_LIGHTNESS
    val textArgb = if (hasDarkText) {
        createHslArgb(
            hue = hue,
            saturation = DARK_TEXT_SATURATION,
            lightness = DARK_TEXT_LIGHTNESS,
        )
    } else {
        WHITE_ARGB
    }
    val subtitleAlpha = if (hasDarkText) DARK_SUBTITLE_ALPHA else LIGHT_SUBTITLE_ALPHA
    val endLightness = if (hasDarkText) {
        (lightness + CUSTOM_END_LIGHTENING).coerceAtMost(CUSTOM_MAX_END_LIGHTNESS)
    } else {
        (lightness - CUSTOM_END_DARKENING).coerceAtLeast(CUSTOM_MIN_END_LIGHTNESS)
    }
    return ShareCardColors(
        startArgb = toSwatchArgb(),
        endArgb = ShareCardCustomColor(
            hue = (hue + CUSTOM_END_HUE_SHIFT) % FULL_TURN,
            lightness = endLightness,
        ).toSwatchArgb(),
        textArgb = textArgb,
        subtitleArgb = textArgb.withAlpha(subtitleAlpha),
    )
}

// Why: the same formula as Compose's Color.hsl, so the colors match the ones the Compose card drew before.
private fun createHslArgb(
    hue: Int,
    saturation: Float,
    lightness: Float,
): Long {
    val red = getHslChannel(
        offset = RED_OFFSET,
        hue = hue,
        saturation = saturation,
        lightness = lightness,
    )
    val green = getHslChannel(
        offset = GREEN_OFFSET,
        hue = hue,
        saturation = saturation,
        lightness = lightness,
    )
    val blue = getHslChannel(
        offset = BLUE_OFFSET,
        hue = hue,
        saturation = saturation,
        lightness = lightness,
    )
    return (0xFFL shl ALPHA_SHIFT) or (red shl RED_SHIFT) or (green shl GREEN_SHIFT) or blue
}

private fun getHslChannel(
    offset: Float,
    hue: Int,
    saturation: Float,
    lightness: Float,
): Long {
    val sector = (offset + hue / HUE_SECTOR_DEGREES) % HUE_SECTORS
    val chroma = saturation * min(lightness, 1f - lightness)
    val value = lightness - chroma * max(-1f, minOf(sector - SECTOR_RISE_END, SECTOR_FALL_START - sector, 1f))
    return toChannel(value)
}

private fun Long.withAlpha(alpha: Float): Long = (toChannel(alpha) shl ALPHA_SHIFT) or (this and RGB_MASK)

private fun toChannel(fraction: Float): Long = (fraction.coerceIn(0f, 1f) * CHANNEL_MAX + ROUNDING).toLong()
