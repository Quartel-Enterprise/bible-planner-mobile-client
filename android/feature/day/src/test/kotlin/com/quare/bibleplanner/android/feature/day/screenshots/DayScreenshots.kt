package com.quare.bibleplanner.android.feature.day.screenshots

import com.quare.bibleplanner.ui.screenshots.testing.README_SCREENSHOTS_LOCALE
import com.quare.bibleplanner.ui.screenshots.testing.README_SCREENSHOTS_SUBDIR
import com.quare.bibleplanner.ui.screenshots.testing.StoreScreenshotBackground
import dev.lucianosantos.storescreenshots.FormFactor
import dev.lucianosantos.storescreenshots.ScreenshotStyle
import dev.lucianosantos.storescreenshots.StoreScreenshotsTest
import org.junit.Test

/** The Play listing's day shot, one subclass per form factor. See docs/store-listing-screenshots.md. */
internal abstract class DayScreenshots(
    formFactor: FormFactor,
) : StoreScreenshotsTest(
        formFactor = formFactor,
        // Why: the screen renders without the app's window insets, so the frame reserves the status bar's height.
        style = ScreenshotStyle(edgeToEdge = false),
    ) {
    // Keep in sync with the App Store art's scripts/store-screenshots/listing-art/copy.tsv: the two listings show
    // the same slot.
    private val bannerCopy = mapOf(
        "en-US" to (
            "Tick off today's reading, chapter by chapter" to
                "Open the day, read, and mark each chapter as you go"
        ),
        "pt-BR" to (
            "Marque a leitura de hoje, capítulo por capítulo" to
                "Abra o dia, leia e vá marcando cada capítulo"
        ),
        "es" to (
            "Marca la lectura de hoy, capítulo por capítulo" to
                "Abre el día, lee y ve marcando cada capítulo"
        ),
    )

    @Test
    fun day() = bannerCopy.forEach { (locale, copy) ->
        val (title, description) = copy
        screenshot(
            locales = listOf(locale),
            title = title,
            description = description,
            backgroundColor = StoreScreenshotBackground,
            fileName = DAY_SCREENSHOT,
        ) {
            DayStoreScreenshotContent(locale = locale)
        }
    }
}

internal class PhoneDayScreenshots : DayScreenshots(formFactor = FormFactor.Phone)

internal class Tablet7DayScreenshots : DayScreenshots(formFactor = FormFactor.Tablet7)

internal class Tablet10DayScreenshots : DayScreenshots(formFactor = FormFactor.Tablet10)

/** The README grid's day shot, in English. See docs/store-listing-screenshots.md for the variant. */
internal class ReadmeDayScreenshots :
    StoreScreenshotsTest(
        formFactor = FormFactor.Phone,
        style = ScreenshotStyle(edgeToEdge = false),
    ) {
    @Test
    fun day() = screenshot(
        backgroundColor = StoreScreenshotBackground,
        locales = listOf(README_SCREENSHOTS_LOCALE),
        subdir = README_SCREENSHOTS_SUBDIR,
        fileName = "day",
    ) {
        DayStoreScreenshotContent(locale = README_SCREENSHOTS_LOCALE)
    }
}
