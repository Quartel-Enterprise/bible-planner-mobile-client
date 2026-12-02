package com.quare.bibleplanner.android.feature.day.screenshots

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.quare.bibleplanner.android.designsystem.theme.ExpressiveTheme
import com.quare.bibleplanner.android.feature.day.DayContent
import com.quare.bibleplanner.core.model.theme.Theme
import com.quare.bibleplanner.feature.daystudy.presentation.component.AiStudyEntryCard
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyCardQuotaUiModel
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyCardUiModel
import com.quare.bibleplanner.ui.theme.AppTheme
import com.quare.bibleplanner.ui.theme.model.LocalTheme
import software.quare.loadable.Loadable

// Why: the prefix is the listing's order, the same slot the shared screen's shot held (see docs/store-listing-screenshots.md).
internal const val DAY_SCREENSHOT = "03_day"

private const val FREE_LIMIT = 3

/**
 * The native day as the Play listing shows it: dark, in the shared theme's colors like the app root
 * draws it, and narrow, since the frame measures its content below the app's wide breakpoint.
 *
 * The study slot draws the same card the app does, with the state its ViewModel would otherwise
 * produce: the app's section resolves a Koin ViewModel that pulls in Supabase and Room. A null mode
 * drops the status badge, so the listing shot advertises the feature rather than a quota.
 */
@Composable
internal fun DayStoreScreenshotContent(locale: String) {
    CompositionLocalProvider(LocalTheme provides Theme.DARK) {
        AppTheme {
            ExpressiveTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    DayContent(
                        state = sampleDayUiState(locale),
                        isWide = false,
                        snackbarHostState = remember { SnackbarHostState() },
                        transitionScopes = null,
                        onEvent = {},
                        studySection = { _, sectionModifier ->
                            AiStudyEntryCard(
                                card = DayStudyCardUiModel(
                                    mode = null,
                                    quota = Loadable.Loaded(
                                        DayStudyCardQuotaUiModel(
                                            remainingFree = FREE_LIMIT,
                                            freeLimit = FREE_LIMIT,
                                        ),
                                    ),
                                    isPro = true,
                                    isRewardedUnlockOffered = false,
                                    rewardedRemainingToday = 0,
                                ),
                                generation = null,
                                isOpening = false,
                                onClick = {},
                                modifier = sectionModifier,
                            )
                        },
                    )
                }
            }
        }
    }
}
