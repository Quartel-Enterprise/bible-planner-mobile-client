package com.quare.bibleplanner.nativeui

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.quare.bibleplanner.AppViewModel
import com.quare.bibleplanner.NativeAppRoot
import com.quare.bibleplanner.android.designsystem.theme.ExpressiveTheme
import com.quare.bibleplanner.android.feature.bibleversion.PendingBibleUpdatesPromptEffect
import com.quare.bibleplanner.android.navigation.root.AndroidRootNavDisplay
import com.quare.bibleplanner.core.navigation.RequiredNativeEntryProvider
import com.quare.bibleplanner.feature.applanguage.presentation.ApplyAppLocaleEffect
import com.quare.bibleplanner.feature.daystudy.domain.model.DayStudyPanelRatio
import com.quare.bibleplanner.feature.daystudy.presentation.component.DayStudyBackgroundGenerationOverlay
import com.quare.bibleplanner.feature.daystudy.presentation.viewmodel.DayStudyPanelViewModel
import com.quare.bibleplanner.feature.inappupdate.presentation.InAppUpdateDownloadOverlay
import com.quare.bibleplanner.ui.theme.AppTheme
import com.quare.bibleplanner.ui.theme.model.LocalTheme
import com.quare.bibleplanner.ui.utils.LocalMainBottomBarState
import com.quare.bibleplanner.ui.utils.LocalMainFabVisibilityState
import com.quare.bibleplanner.ui.utils.LocalNavigationBarInsets
import com.quare.bibleplanner.ui.utils.MainBottomBarState
import com.quare.bibleplanner.ui.utils.MainFabVisibilityState
import com.quare.bibleplanner.ui.utils.bottomPadding
import org.koin.compose.viewmodel.koinViewModel

/*
 * Why: Android's root, in place of the shared AppRoot: it follows the app's theme, language and foreground as AppRoot
 * does, and draws the native entries through AndroidRootNavDisplay. The colors and the locals the screens still read
 * come from :ui:theme and :ui:utils until they move to android/designsystem; so do the study and update cards, which
 * have no native version yet.
 */
internal class AndroidAppRoot(
    private val nativeEntries: RequiredNativeEntryProvider,
) : NativeAppRoot {
    private val readingFractionRange = DayStudyPanelRatio.MIN..DayStudyPanelRatio.MAX

    @Composable
    override fun Content(
        getSpecificColors: @Composable (isAppInDarkTheme: Boolean) -> ColorScheme?,
        onThemeResolved: (isAppInDarkTheme: Boolean) -> Unit,
    ) {
        val appViewModel = koinViewModel<AppViewModel>()
        val theme by appViewModel.themeState.collectAsState()
        val contrast by appViewModel.contrastState.collectAsState()
        LifecycleEventEffect(
            event = Lifecycle.Event.ON_START,
            onEvent = appViewModel::onAppForegrounded,
        )
        LifecycleEventEffect(
            event = Lifecycle.Event.ON_STOP,
            onEvent = appViewModel::onAppBackgrounded,
        )
        ApplyAppLocaleEffect()
        PendingBibleUpdatesPromptEffect()
        val mainBottomBarState = remember { MainBottomBarState() }
        val mainFabVisibilityState = remember { MainFabVisibilityState() }
        CompositionLocalProvider(
            LocalTheme provides theme,
            LocalNavigationBarInsets provides WindowInsets.navigationBars,
            LocalMainBottomBarState provides mainBottomBarState,
            LocalMainFabVisibilityState provides mainFabVisibilityState,
        ) {
            AppTheme(
                getSpecificColors = getSpecificColors,
                onThemeResolved = onThemeResolved,
                contrastType = contrast,
            ) {
                ExpressiveTheme {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background,
                    ) {
                        RootNavDisplay()
                    }
                }
            }
        }
    }

    @Composable
    private fun RootNavDisplay() {
        val dayStudyPanelViewModel = koinViewModel<DayStudyPanelViewModel>()
        val readingFraction by dayStudyPanelViewModel.readingFraction.collectAsState()
        AndroidRootNavDisplay(
            entryFor = nativeEntries::entryFor,
            readingFraction = readingFraction,
            readingFractionRange = readingFractionRange,
            onReadingFractionCommit = dayStudyPanelViewModel::onReadingFractionChanged,
            modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            overlays = { isWide, bottomInsetPx ->
                RootCardsOverlay(
                    isWide = isWide,
                    bottomInsetPx = bottomInsetPx,
                )
            },
        )
    }

    @Composable
    private fun BoxScope.RootCardsOverlay(
        isWide: Boolean,
        bottomInsetPx: () -> Float,
    ) {
        DayStudyBackgroundGenerationOverlay(isWide = isWide)
        InAppUpdateDownloadOverlay(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .bottomPadding(heightPx = bottomInsetPx),
        )
    }
}
