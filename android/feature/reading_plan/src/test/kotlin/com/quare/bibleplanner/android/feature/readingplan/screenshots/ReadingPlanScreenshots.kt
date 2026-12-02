package com.quare.bibleplanner.android.feature.readingplan.screenshots

import com.quare.bibleplanner.core.model.theme.Theme
import com.quare.bibleplanner.ui.screenshots.testing.README_SCREENSHOTS_LOCALE
import com.quare.bibleplanner.ui.screenshots.testing.README_SCREENSHOTS_SUBDIR
import com.quare.bibleplanner.ui.screenshots.testing.StoreScreenshotBackground
import dev.lucianosantos.storescreenshots.FormFactor
import dev.lucianosantos.storescreenshots.ScreenshotStyle
import dev.lucianosantos.storescreenshots.StoreScreenshotsTest
import org.junit.Test

/** The Play listing's dark and light plan shots, one subclass per form factor. See docs/store-listing-screenshots.md. */
internal abstract class ReadingPlanScreenshots(
    formFactor: FormFactor,
) : StoreScreenshotsTest(
        formFactor = formFactor,
        // Why: the screen renders without the app's window insets, so the frame reserves the status bar's height.
        style = ScreenshotStyle(edgeToEdge = false),
    ) {
    // Keep both banner maps in sync with the App Store one in :feature:reading_plan (androidHostTest ReadingPlanScreenshots): the two listings show the same slots.
    private val bannerCopy = mapOf(
        "en-US" to
            (
                "Your whole Bible, one day at a time" to
                    "A plan that keeps its place, so you always know what to read next"
            ),
        "pt-BR" to
            (
                "A Bíblia inteira, um dia por vez" to
                    "Um plano que guarda o seu lugar, para você sempre saber o que ler a seguir"
            ),
        "es" to
            (
                "La Biblia entera, un día a la vez" to
                    "Un plan que guarda tu lugar, para que siempre sepas qué leer después"
            ),
    )
    private val lightBannerCopy = mapOf(
        "en-US" to (
            "Light or dark, it follows you" to
                "The same plan, in the theme you actually read in"
        ),
        "pt-BR" to (
            "Claro ou escuro, ele acompanha" to
                "O mesmo plano, no tema em que você realmente lê"
        ),
        "es" to (
            "Claro u oscuro, te acompaña" to
                "El mismo plan, en el tema en que de verdad lees"
        ),
    )

    @Test
    fun readingPlan() = planShots(
        copyByLocale = bannerCopy,
        fileName = READING_PLAN_SCREENSHOT,
        theme = Theme.DARK,
    )

    @Test
    fun readingPlanLight() = planShots(
        copyByLocale = lightBannerCopy,
        fileName = READING_PLAN_LIGHT_SCREENSHOT,
        theme = Theme.LIGHT,
    )

    private fun planShots(
        copyByLocale: Map<String, Pair<String, String>>,
        fileName: String,
        theme: Theme,
    ) {
        copyByLocale.forEach { (locale, copy) ->
            val (title, description) = copy
            screenshot(
                locales = listOf(locale),
                title = title,
                description = description,
                backgroundColor = StoreScreenshotBackground,
                fileName = fileName,
            ) {
                ReadingPlanStoreScreenshotContent(theme = theme)
            }
        }
    }
}

internal class PhoneReadingPlanScreenshots : ReadingPlanScreenshots(formFactor = FormFactor.Phone)

internal class Tablet7ReadingPlanScreenshots : ReadingPlanScreenshots(formFactor = FormFactor.Tablet7)

internal class Tablet10ReadingPlanScreenshots : ReadingPlanScreenshots(formFactor = FormFactor.Tablet10)

/** The README grid's two plan shots. See docs/store-listing-screenshots.md for the variant. */
internal class ReadmeReadingPlanScreenshots :
    StoreScreenshotsTest(
        formFactor = FormFactor.Phone,
        style = ScreenshotStyle(edgeToEdge = false),
    ) {
    @Test
    fun plan() = screenshot(
        backgroundColor = StoreScreenshotBackground,
        locales = listOf(README_SCREENSHOTS_LOCALE),
        subdir = README_SCREENSHOTS_SUBDIR,
        fileName = "plan",
    ) {
        ReadingPlanStoreScreenshotContent(theme = Theme.DARK)
    }

    @Test
    fun planLight() = screenshot(
        backgroundColor = StoreScreenshotBackground,
        locales = listOf(README_SCREENSHOTS_LOCALE),
        subdir = README_SCREENSHOTS_SUBDIR,
        fileName = "plan_light",
    ) {
        ReadingPlanStoreScreenshotContent(theme = Theme.LIGHT)
    }
}
