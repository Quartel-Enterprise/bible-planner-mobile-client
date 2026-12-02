package com.quare.bibleplanner.android.feature.day.screenshots

import androidx.compose.ui.graphics.Color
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
    // Keep in sync with the App Store copy in :feature:day (androidHostTest DayScreenshots): the two listings show the same slot.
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
            backgroundColor = Color(BACKGROUND),
            fileName = DAY_SCREENSHOT,
        ) {
            DayStoreScreenshotContent(locale = locale)
        }
    }

    private companion object {
        const val BACKGROUND = 0xFF141C3D
    }
}

internal class PhoneDayScreenshots : DayScreenshots(formFactor = FormFactor.Phone)

internal class Tablet7DayScreenshots : DayScreenshots(formFactor = FormFactor.Tablet7)

internal class Tablet10DayScreenshots : DayScreenshots(formFactor = FormFactor.Tablet10)
