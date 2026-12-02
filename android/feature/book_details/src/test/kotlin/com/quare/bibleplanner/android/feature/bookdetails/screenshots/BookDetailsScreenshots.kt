package com.quare.bibleplanner.android.feature.bookdetails.screenshots

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.quare.bibleplanner.android.designsystem.theme.AppTheme
import com.quare.bibleplanner.android.designsystem.theme.ExpressiveTheme
import com.quare.bibleplanner.android.feature.bookdetails.BookDetailsContent
import com.quare.bibleplanner.core.model.theme.ContrastType
import com.quare.bibleplanner.core.model.theme.Theme
import com.quare.bibleplanner.ui.screenshots.testing.README_SCREENSHOTS_LOCALE
import com.quare.bibleplanner.ui.screenshots.testing.README_SCREENSHOTS_SUBDIR
import com.quare.bibleplanner.ui.screenshots.testing.StoreScreenshotBackground
import dev.lucianosantos.storescreenshots.DeviceMockup
import dev.lucianosantos.storescreenshots.FormFactor
import dev.lucianosantos.storescreenshots.MockupOrientation
import dev.lucianosantos.storescreenshots.ScreenshotCanvas
import dev.lucianosantos.storescreenshots.ScreenshotStyle
import dev.lucianosantos.storescreenshots.StoreScreenshotsTest
import org.junit.Test

/** The README grid's book shot. See docs/store-listing-screenshots.md for the variant. */
internal class ReadmeBookDetailsScreenshots :
    StoreScreenshotsTest(
        formFactor = FormFactor.Phone,
        style = ScreenshotStyle(edgeToEdge = false),
    ) {
    @Test
    fun book() = screenshot(
        backgroundColor = StoreScreenshotBackground,
        locales = listOf(README_SCREENSHOTS_LOCALE),
        subdir = README_SCREENSHOTS_SUBDIR,
        fileName = "book",
    ) {
        BookDetailsStoreScreenshotContent()
    }
}

/**
 * The one landscape shot: the same screen splits into two columns above 600dp, which is the whole
 * argument of the README's multiplatform section, and a portrait frame cannot show it.
 */
internal class ReadmeBookDetailsWideScreenshots :
    StoreScreenshotsTest(
        formFactor = FormFactor.Tablet10,
        canvas = ScreenshotCanvas.dp(1280, 880),
        style = ScreenshotStyle(
            edgeToEdge = false,
            mockupFrame = { content ->
                DeviceMockup(
                    formFactor = FormFactor.Tablet10,
                    orientation = MockupOrientation.Landscape,
                    edgeToEdge = false,
                    content = content,
                )
            },
        ),
    ) {
    @Test
    fun bookWide() = screenshot(
        backgroundColor = StoreScreenshotBackground,
        locales = listOf(README_SCREENSHOTS_LOCALE),
        subdir = README_SCREENSHOTS_SUBDIR,
        fileName = "wide_book",
    ) {
        BookDetailsStoreScreenshotContent()
    }
}

/** The native book details, dark, in the app's colors like the app root draws it. */
@Composable
private fun BookDetailsStoreScreenshotContent() {
    AppTheme(
        theme = Theme.DARK,
        contrastType = ContrastType.Standard,
    ) {
        ExpressiveTheme {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background,
            ) {
                BookDetailsContent(
                    state = sampleBookDetailsUiState(),
                    transitionScopes = null,
                    onEvent = {},
                )
            }
        }
    }
}
