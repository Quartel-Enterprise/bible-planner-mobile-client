package com.quare.bibleplanner.ui.screenshots.testing

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

/**
 * The bare screens of Google Play's listing art (scripts/store-screenshots/listing-art): a native screen with its
 * sample data, with no frame or words, one PNG per device, language and screen, which compose.mjs lays out as it does
 * the App Store's captures. Each module's subclass names its screens in a companion `@Parameters` function that
 * returns [playArtCases]. configurePlayStoreScreenshots in build-logic hands it the output folder and the languages of
 * scripts/store-screenshots/locales.tsv. See docs/store-listing-screenshots.md.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [PlayArtCaptures.ROBOLECTRIC_SDK])
abstract class PlayArtCaptures(
    private val case: PlayArtCase,
) {
    private val compose = createComposeRule()

    // Why: first, since the compose rule starts its activity with the qualifiers it finds.
    private val qualifiers = object : TestWatcher() {
        private val defaultLocale = Locale.getDefault()

        override fun starting(description: Description) {
            RuntimeEnvironment.setQualifiers("${case.localeQualifier}-${case.device.qualifiers}")
            // Why: the qualifiers change the configuration's locale only, and what reads the JVM's default (Compose's
            // Locale.current, String.format) would still draw the process's language, as ScreenshotTest guards too.
            Locale.setDefault(Locale.forLanguageTag(case.tag))
        }

        override fun finished(description: Description) {
            Locale.setDefault(defaultLocale)
        }
    }

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(qualifiers).around(compose)

    @Test
    fun capture() {
        val output = File(
            checkNotNull(System.getProperty(OUTPUT_DIRECTORY_PROPERTY)) {
                "$OUTPUT_DIRECTORY_PROPERTY is not set: configurePlayStoreScreenshots sets it"
            },
        )
        compose.setContent { case.screen.content(case) }
        compose.waitForIdle()
        case.screen.beforeCapture(compose, case.tag)
        compose.waitForIdle()
        val screen = compose
            .onRoot()
            .captureToImage()
            .asAndroidBitmap()
        val file = File(output, "${case.device.directory}/${case.tag}/${case.screen.fileName}.png")
        file.parentFile?.mkdirs()
        file.outputStream().use { stream ->
            createWithStatusBarStrip(screen).compress(Bitmap.CompressFormat.PNG, FULL_QUALITY, stream)
        }
    }

    // Why: the screens draw without the window's insets, as under a status bar the art draws itself, so the capture
    // gets the status bar's strip on top, in the color of the screen's own top edge.
    private fun createWithStatusBarStrip(screen: Bitmap): Bitmap {
        val strip = (STATUS_BAR_HEIGHT_DP * screen.width / case.device.widthDp.toFloat()).roundToInt()
        val whole = Bitmap.createBitmap(screen.width, screen.height + strip, Bitmap.Config.ARGB_8888)
        Canvas(whole).apply {
            drawColor(screen.getPixel(0, 0))
            drawBitmap(screen, 0f, strip.toFloat(), null)
        }
        return whole
    }

    private companion object {
        // The SDK the screenshot tests render on (ScreenshotTest): Robolectric has no SDK 37 yet.
        const val ROBOLECTRIC_SDK = 35
        const val OUTPUT_DIRECTORY_PROPERTY = "playArt.outputDir"
        const val FULL_QUALITY = 100
    }
}
