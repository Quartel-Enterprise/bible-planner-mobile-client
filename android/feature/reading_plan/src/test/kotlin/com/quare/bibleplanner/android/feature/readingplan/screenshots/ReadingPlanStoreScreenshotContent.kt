package com.quare.bibleplanner.android.feature.readingplan.screenshots

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import com.quare.bibleplanner.android.designsystem.theme.ExpressiveTheme
import com.quare.bibleplanner.android.feature.readingplan.ReadingPlanContent
import com.quare.bibleplanner.core.model.theme.Theme
import com.quare.bibleplanner.ui.theme.AppTheme
import com.quare.bibleplanner.ui.theme.model.LocalTheme

// Why: the prefixes are the listing's order, the same slots the shared screen's shots held (see docs/store-listing-screenshots.md).
internal const val READING_PLAN_SCREENSHOT = "01_reading_plan"
internal const val READING_PLAN_LIGHT_SCREENSHOT = "06_reading_plan_light"

/**
 * The native plan tab as the Play listing shows it, in [theme] and the shared theme's colors like the
 * app root draws it, with no tab bar below it.
 */
@Composable
internal fun ReadingPlanStoreScreenshotContent(theme: Theme) {
    CompositionLocalProvider(LocalTheme provides theme) {
        AppTheme {
            ExpressiveTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    ReadingPlanContent(
                        state = sampleReadingPlanUiState(),
                        transitionScopes = null,
                        onEvent = {},
                    )
                }
            }
        }
    }
}
