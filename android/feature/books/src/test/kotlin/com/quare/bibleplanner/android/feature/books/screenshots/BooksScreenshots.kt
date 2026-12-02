package com.quare.bibleplanner.android.feature.books.screenshots

import com.quare.bibleplanner.ui.screenshots.testing.README_SCREENSHOTS_LOCALE
import com.quare.bibleplanner.ui.screenshots.testing.README_SCREENSHOTS_SUBDIR
import com.quare.bibleplanner.ui.screenshots.testing.StoreScreenshotBackground
import dev.lucianosantos.storescreenshots.FormFactor
import dev.lucianosantos.storescreenshots.ScreenshotStyle
import dev.lucianosantos.storescreenshots.StoreScreenshotsTest
import org.junit.Test

/** The Play listing's books shot, one subclass per form factor. See docs/store-listing-screenshots.md. */
internal abstract class BooksScreenshots(
    formFactor: FormFactor,
) : StoreScreenshotsTest(
        formFactor = formFactor,
        // Why: the screen renders without the app's window insets, so the frame reserves the status bar's height.
        style = ScreenshotStyle(edgeToEdge = false),
    ) {
    private val bannerCopy = mapOf(
        "en-US" to (
            "Every book, always at hand" to
                "Track your progress through all 66 books of the Bible"
        ),
        "pt-BR" to (
            "Todos os livros sempre à mão" to
                "Acompanhe seu progresso nos 66 livros da Bíblia"
        ),
        "es" to (
            "Todos los libros siempre a mano" to
                "Sigue tu progreso en los 66 libros de la Biblia"
        ),
    )

    @Test
    fun books() = bannerCopy.forEach { (locale, copy) ->
        val (title, description) = copy
        screenshot(
            locales = listOf(locale),
            title = title,
            description = description,
            backgroundColor = StoreScreenshotBackground,
            fileName = BOOKS_SCREENSHOT,
        ) {
            BooksStoreScreenshotContent()
        }
    }
}

internal class PhoneBooksScreenshots : BooksScreenshots(formFactor = FormFactor.Phone)

internal class Tablet7BooksScreenshots : BooksScreenshots(formFactor = FormFactor.Tablet7)

internal class Tablet10BooksScreenshots : BooksScreenshots(formFactor = FormFactor.Tablet10)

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
