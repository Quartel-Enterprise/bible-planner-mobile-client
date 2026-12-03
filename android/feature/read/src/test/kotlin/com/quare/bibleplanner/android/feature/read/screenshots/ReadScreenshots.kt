package com.quare.bibleplanner.android.feature.read.screenshots

import com.quare.bibleplanner.ui.screenshots.testing.README_SCREENSHOTS_LOCALE
import com.quare.bibleplanner.ui.screenshots.testing.README_SCREENSHOTS_SUBDIR
import com.quare.bibleplanner.ui.screenshots.testing.StoreScreenshotBackground
import dev.lucianosantos.storescreenshots.FormFactor
import dev.lucianosantos.storescreenshots.ScreenshotStyle
import dev.lucianosantos.storescreenshots.StoreScreenshotsTest
import org.junit.Test

/** The Play listing's reader shot, one subclass per form factor. See docs/store-listing-screenshots.md. */
internal abstract class ReadScreenshots(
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
            "Read the chapter right where you are" to
                "The passage of the day, without leaving the plan behind"
        ),
        "pt-BR" to (
            "Leia o capítulo ali mesmo" to
                "A passagem do dia, sem sair de perto do plano"
        ),
        "es" to (
            "Lee el capítulo allí mismo" to
                "El pasaje del día, sin alejarte del plan"
        ),
    )

    @Test
    fun read() = bannerCopy.forEach { (locale, copy) ->
        val (title, description) = copy
        screenshot(
            locales = listOf(locale),
            title = title,
            description = description,
            backgroundColor = StoreScreenshotBackground,
            fileName = READ_SCREENSHOT,
        ) {
            ReadStoreScreenshotContent(locale = locale)
        }
    }
}

internal class PhoneReadScreenshots : ReadScreenshots(formFactor = FormFactor.Phone)

internal class Tablet7ReadScreenshots : ReadScreenshots(formFactor = FormFactor.Tablet7)

internal class Tablet10ReadScreenshots : ReadScreenshots(formFactor = FormFactor.Tablet10)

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
