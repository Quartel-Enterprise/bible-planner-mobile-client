package com.quare.bibleplanner.feature.verse.share.presentation.mapper

import com.quare.bibleplanner.core.image.EncodedImage
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareCardBackground
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareCardBackgroundUiModel
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareCardColors
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareCardCustomColor
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ShareCardColorsMapperTest {
    @Test
    fun `GIVEN a preset WHEN mapping it to colors THEN keeps the ARGB values of the preset`() {
        // Given
        val preset = ShareCardBackgroundUiModel.Preset(ShareCardBackground.PARCHMENT)

        // When
        val colors = preset.toColors()

        // Then
        assertEquals(
            expected = ShareCardColors(
                startArgb = 0xFFF7EDDE,
                endArgb = 0xFFE9D5BD,
                textArgb = 0xFF3A2F22,
                subtitleArgb = 0xA63A2F22,
            ),
            actual = colors,
        )
    }

    @Test
    fun `GIVEN a photo WHEN mapping it to colors THEN uses white text over a black scrim darker at the bottom`() {
        // Given
        val photo = ShareCardBackgroundUiModel.Photo(
            EncodedImage(
                bytes = byteArrayOf(1),
                width = 1,
                height = 1,
            ),
        )

        // When
        val colors = photo.toColors()

        // Then
        assertEquals(
            expected = ShareCardColors(
                startArgb = 0x33000000,
                endArgb = 0xA6000000,
                textArgb = 0xFFFFFFFF,
                subtitleArgb = 0xB8FFFFFF,
            ),
            actual = colors,
        )
    }

    @Test
    fun `GIVEN a red hue at mid lightness WHEN mapping it to a swatch THEN returns the half saturated red`() {
        // Given
        val color = ShareCardCustomColor(
            hue = 0,
            lightness = 50,
        )

        // When
        val swatch = color.toSwatchArgb()

        // Then
        assertEquals(
            expected = 0xFFBF4040,
            actual = swatch,
        )
    }

    @Test
    fun `GIVEN a dark custom color WHEN mapping it to colors THEN uses white text with the light subtitle alpha`() {
        // Given
        val color = ShareCardCustomColor(
            hue = 0,
            lightness = 50,
        )

        // When
        val colors = ShareCardBackgroundUiModel.Custom(color).toColors()

        // Then
        assertEquals(
            expected = ShareCardColors(
                startArgb = 0xFFBF4040,
                endArgb = ShareCardCustomColor(
                    hue = 12,
                    lightness = 32,
                ).toSwatchArgb(),
                textArgb = 0xFFFFFFFF,
                subtitleArgb = 0xB8FFFFFF,
            ),
            actual = colors,
        )
    }

    @Test
    fun `GIVEN a light custom color WHEN mapping it to colors THEN the subtitle is the dark text at 65 percent`() {
        // Given
        val color = ShareCardCustomColor(
            hue = 0,
            lightness = 70,
        )

        // When
        val colors = ShareCardBackgroundUiModel.Custom(color).toColors()

        // Then
        assertEquals(
            expected = 0xA6000000 or (colors.textArgb and 0xFFFFFF),
            actual = colors.subtitleArgb,
        )
    }
}
