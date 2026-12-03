package com.quare.bibleplanner.android.feature.read.screenshots

import com.quare.bibleplanner.ui.screenshots.testing.PlayArtCaptures
import com.quare.bibleplanner.ui.screenshots.testing.PlayArtCase
import com.quare.bibleplanner.ui.screenshots.testing.PlayArtScreen
import com.quare.bibleplanner.ui.screenshots.testing.README_SCREENSHOTS_LOCALE
import com.quare.bibleplanner.ui.screenshots.testing.README_SCREENSHOTS_SUBDIR
import com.quare.bibleplanner.ui.screenshots.testing.StoreScreenshotBackground
import com.quare.bibleplanner.ui.screenshots.testing.playArtCases
import dev.lucianosantos.storescreenshots.FormFactor
import dev.lucianosantos.storescreenshots.ScreenshotStyle
import dev.lucianosantos.storescreenshots.StoreScreenshotsTest
import org.junit.Test
import org.robolectric.ParameterizedRobolectricTestRunner

/**
 * The bare reader screen of Google Play's listing art, on each Play device and in each listing language, which
 * scripts/store-screenshots/listing-art/compose.mjs lays out. See docs/store-listing-screenshots.md.
 */
internal class ReadPlayArtCaptures(
    case: PlayArtCase,
) : PlayArtCaptures(case) {
    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun cases(): List<Array<Any>> = playArtCases(
            PlayArtScreen(fileName = READ_SCREENSHOT) { case -> ReadStoreScreenshotContent(locale = case.tag) },
        )
    }
}

/** The README grid's reader shots. See docs/store-listing-screenshots.md for the variant. */
internal class ReadmeReadScreenshots :
    StoreScreenshotsTest(
        formFactor = FormFactor.Phone,
        style = ScreenshotStyle(edgeToEdge = false),
    ) {
    @Test
    fun reader() = readmeScreenshot(
        fileName = "reader",
        areVersesHighlighted = false,
    )

    @Test
    fun highlights() = readmeScreenshot(
        fileName = "highlights",
        areVersesHighlighted = true,
    )

    private fun readmeScreenshot(
        fileName: String,
        areVersesHighlighted: Boolean,
    ) {
        screenshot(
            backgroundColor = StoreScreenshotBackground,
            locales = listOf(README_SCREENSHOTS_LOCALE),
            subdir = README_SCREENSHOTS_SUBDIR,
            fileName = fileName,
        ) {
            ReadStoreScreenshotContent(
                locale = README_SCREENSHOTS_LOCALE,
                areVersesHighlighted = areVersesHighlighted,
            )
        }
    }
}
