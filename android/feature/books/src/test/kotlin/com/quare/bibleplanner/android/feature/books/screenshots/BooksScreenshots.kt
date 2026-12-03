package com.quare.bibleplanner.android.feature.books.screenshots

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
 * The bare Books screen of Google Play's listing art, on each Play device and in each listing language, which
 * scripts/store-screenshots/listing-art/compose.mjs lays out. See docs/store-listing-screenshots.md.
 */
internal class BooksPlayArtCaptures(
    case: PlayArtCase,
) : PlayArtCaptures(case) {
    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun cases(): List<Array<Any>> = playArtCases(
            PlayArtScreen(fileName = BOOKS_SCREENSHOT) { BooksStoreScreenshotContent() },
        )
    }
}

/** The README grid's books shot. See docs/store-listing-screenshots.md for the variant. */
internal class ReadmeBooksScreenshots :
    StoreScreenshotsTest(
        formFactor = FormFactor.Phone,
        style = ScreenshotStyle(edgeToEdge = false),
    ) {
    @Test
    fun books() = screenshot(
        backgroundColor = StoreScreenshotBackground,
        locales = listOf(README_SCREENSHOTS_LOCALE),
        subdir = README_SCREENSHOTS_SUBDIR,
        fileName = "books",
    ) {
        BooksStoreScreenshotContent()
    }
}
