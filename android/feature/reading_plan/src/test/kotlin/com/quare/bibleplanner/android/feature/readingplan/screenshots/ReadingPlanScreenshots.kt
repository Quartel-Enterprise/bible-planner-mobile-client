package com.quare.bibleplanner.android.feature.readingplan.screenshots

import com.quare.bibleplanner.core.model.theme.Theme
import com.quare.bibleplanner.ui.screenshots.testing.PlayArtCaptures
import com.quare.bibleplanner.ui.screenshots.testing.PlayArtCase
import com.quare.bibleplanner.ui.screenshots.testing.PlayArtScreen
import com.quare.bibleplanner.ui.screenshots.testing.playArtCases
import org.robolectric.ParameterizedRobolectricTestRunner

/**
 * The bare plan screens of Google Play's listing art, on each Play device and in each listing language, which
 * scripts/store-screenshots/listing-art/compose.mjs lays out. See docs/store-listing-screenshots.md.
 */
internal class ReadingPlanPlayArtCaptures(
    case: PlayArtCase,
) : PlayArtCaptures(case) {
    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun cases(): List<Array<Any>> = playArtCases(
            PlayArtScreen(fileName = READING_PLAN_SCREENSHOT) { ReadingPlanStoreScreenshotContent(theme = Theme.DARK) },
            PlayArtScreen(
                fileName = READING_PLAN_LIGHT_SCREENSHOT,
            ) { ReadingPlanStoreScreenshotContent(theme = Theme.LIGHT) },
        )
    }
}
