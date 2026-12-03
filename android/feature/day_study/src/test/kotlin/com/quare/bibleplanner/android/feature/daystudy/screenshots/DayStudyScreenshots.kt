package com.quare.bibleplanner.android.feature.daystudy.screenshots

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.quare.bibleplanner.android.feature.daystudy.R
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
import org.robolectric.RuntimeEnvironment
import java.util.Locale

/**
 * The bare study screens of Google Play's listing art, the summary and the questions, on each Play device and in each
 * listing language, which scripts/store-screenshots/listing-art/compose.mjs lays out. The context tab is the App
 * Store's alone, since Play holds eight shots per device. See docs/store-listing-screenshots.md.
 */
internal class DayStudyPlayArtCaptures(
    case: PlayArtCase,
) : PlayArtCaptures(case) {
    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun cases(): List<Array<Any>> = playArtCases(
            PlayArtScreen(fileName = DAY_STUDY_SCREENSHOT) { case -> content(case) },
            PlayArtScreen(
                fileName = DAY_STUDY_QUESTIONS_SCREENSHOT,
                // Opening the first question shows that the tab answers them, not just lists them.
                beforeCapture = { rule, tag ->
                    rule.onNodeWithText(questionsTabLabel(tag)).performClick()
                    rule.onNodeWithText(firstQuestion(tag)).performClick()
                },
            ) { case -> content(case) },
        )

        @Composable
        private fun content(case: PlayArtCase) {
            DayStudyStoreScreenshotContent(
                locale = case.tag,
                isWide = case.device.isWide,
            )
        }

        // Why: read in the shot's own locale, so the click finds the tab whatever locale the test process runs in.
        private fun questionsTabLabel(locale: String): String {
            val configuration = Configuration().apply { setLocale(Locale.forLanguageTag(locale)) }
            return RuntimeEnvironment
                .getApplication()
                .createConfigurationContext(configuration)
                .getString(R.string.day_study_tab_questions)
        }
    }
}

/** The README grid's study shot. See docs/store-listing-screenshots.md for the variant. */
internal class ReadmeDayStudyScreenshots :
    StoreScreenshotsTest(
        formFactor = FormFactor.Phone,
        style = ScreenshotStyle(edgeToEdge = false),
    ) {
    @Test
    fun study() = screenshot(
        backgroundColor = StoreScreenshotBackground,
        locales = listOf(README_SCREENSHOTS_LOCALE),
        subdir = README_SCREENSHOTS_SUBDIR,
        fileName = "study",
    ) {
        DayStudyStoreScreenshotContent(
            locale = README_SCREENSHOTS_LOCALE,
            isWide = false,
        )
    }
}
