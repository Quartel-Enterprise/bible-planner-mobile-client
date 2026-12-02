package com.quare.bibleplanner.android.feature.daystudy.screenshots

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.quare.bibleplanner.android.designsystem.theme.AppTheme
import com.quare.bibleplanner.android.designsystem.theme.ExpressiveTheme
import com.quare.bibleplanner.android.feature.daystudy.DayStudyContent
import com.quare.bibleplanner.core.model.theme.ContrastType
import com.quare.bibleplanner.core.model.theme.Theme
import com.quare.bibleplanner.core.provider.platform.Platform

// Why: the prefixes are the listing's order, the same slots the shared screen's shots held (see docs/store-listing-screenshots.md).
internal const val DAY_STUDY_SCREENSHOT = "04_day_study"
internal const val DAY_STUDY_QUESTIONS_SCREENSHOT = "08_day_study_questions"

/**
 * The native day study as the Play listing shows it: dark, in the app's colors like the app root draws
 * it. [isWide] is handed in by form factor, since the frame measures its content below the app's wide
 * breakpoint even on the 10" tablet.
 */
@Composable
internal fun DayStudyStoreScreenshotContent(
    locale: String,
    isWide: Boolean,
) {
    AppTheme(
        theme = Theme.DARK,
        contrastType = ContrastType.Standard,
    ) {
        ExpressiveTheme {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background,
            ) {
                DayStudyContent(
                    state = sampleDayStudyUiState(
                        locale = locale,
                        platform = Platform.Android,
                    ),
                    isWide = isWide,
                    snackbarHostState = remember { SnackbarHostState() },
                    onEvent = {},
                    onNavigateBack = {},
                )
            }
        }
    }
}
