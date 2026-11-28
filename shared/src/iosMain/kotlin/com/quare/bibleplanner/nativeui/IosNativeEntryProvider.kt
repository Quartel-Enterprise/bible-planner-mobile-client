package com.quare.bibleplanner.nativeui

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.NavDisplay
import com.quare.bibleplanner.core.model.route.ChapterListeningPlayerNavRoute
import com.quare.bibleplanner.core.model.route.DayNavRoute
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import com.quare.bibleplanner.core.model.route.ReadNavRoute
import com.quare.bibleplanner.core.model.route.ReleaseNotesNavRoute
import com.quare.bibleplanner.core.model.route.VerseSelectionNavRoute
import com.quare.bibleplanner.core.model.route.getDayStudyMainPane
import com.quare.bibleplanner.core.model.route.getReaderPane
import com.quare.bibleplanner.core.model.route.getSheetPane
import com.quare.bibleplanner.core.model.route.getVerseSelectionPane
import com.quare.bibleplanner.core.navigation.NativeEntryProvider
import com.quare.bibleplanner.core.navigation.slot.RootDayCompletionBanner
import com.quare.bibleplanner.feature.releasenotes.presentation.nativescreen.ReleaseNotesNativeRoot
import com.quare.bibleplanner.ui.utils.LocalIsWideLayout
import com.quare.bibleplanner.ui.utils.ReserveBottomOverlayHeightEffect
import com.quare.bibleplanner.ui.utils.sheet.SheetExitAnimationEffect
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

internal class IosNativeEntryProvider(
    private val screenFactory: NativeScreenFactory,
) : NativeEntryProvider {
    private val sheetEntries = IosNativeSheetEntries(screenFactory)
    private val instantTransition: ContentTransform = EnterTransition.None togetherWith ExitTransition.None

    override fun entryFor(key: NavKey): NavEntry<NavKey>? = when (key) {
        is ReleaseNotesNavRoute -> NavEntry(key) {
            val uriHandler = LocalUriHandler.current
            ReleaseNotesNativeRoot(openUrl = { url -> uriHandler.openUri(url) })
        }

        // Why: the study panel scene puts the day study beside an entry that carries this metadata on wide screens.
        is DayNavRoute -> NavEntry<NavKey>(
            key = key,
            metadata = getDayStudyMainPane(),
        ) {
            NativeDayContent(route = key)
        }

        is PaywallNavRoute -> NavEntry(key) {
            NativeScreenContent(
                key = PAYWALL_KEY,
                createScreen = { screenFactory.createPaywallScreen(key) },
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Why: the verse selection and study panel scenes find the reader by this metadata.
        is ReadNavRoute -> NavEntry<NavKey>(
            key = key,
            metadata = getReaderPane(),
        ) {
            NativeReadContent(route = key)
        }

        is ChapterListeningPlayerNavRoute -> NavEntry<NavKey>(
            key = key,
            metadata = getSheetPane(),
        ) {
            NativeListeningPlayerContent()
        }

        /*
         * Why: the verse selection scene puts the panel beside or over the reader by this metadata. NavDisplay keys
         * transitions on scene class, so the swap stays instant and the SwiftUI panel slides in by itself.
         */
        VerseSelectionNavRoute -> NavEntry<NavKey>(
            key = key,
            metadata = getVerseSelectionPane() +
                NavDisplay.transitionSpec { instantTransition } +
                NavDisplay.popTransitionSpec { instantTransition } +
                NavDisplay.predictivePopTransitionSpec { instantTransition },
        ) {
            NativeVerseSelectionContent()
        }

        else -> sheetEntries.entryFor(key)
    }

    @Composable
    private fun NativeDayContent(route: DayNavRoute) {
        val screen = rememberNativeScreen(key = DAY_KEY) { screenFactory.createDayScreen(route) }
        val isWide = LocalIsWideLayout.current
        LaunchedEffect(screen, isWide) {
            screen.onWideLayoutChange(isWide)
        }
        NativeScreenContent(
            screen = screen,
            modifier = Modifier.fillMaxSize(),
        )
    }

    @Composable
    private fun NativeReadContent(route: ReadNavRoute) {
        val hostedScreen = rememberNativeScreen(key = READ_KEY) {
            val host = NativeReadHost()
            HostedReadScreen(
                host = host,
                screen = screenFactory.createReadScreen(
                    route = route,
                    host = host,
                ),
            )
        }
        val host = hostedScreen.host
        val isWide = LocalIsWideLayout.current
        LaunchedEffect(hostedScreen, isWide) {
            hostedScreen.screen.onWideLayoutChange(isWide)
        }
        val density = LocalDensity.current
        // Why: reads the host's state inside the lambda, so the reservation follows the bar instead of its first height.
        ReserveBottomOverlayHeightEffect {
            with(density) { host.bottomBarHeightPoints.dp.toPx() }
        }
        Box(modifier = Modifier.fillMaxSize()) {
            NativeScreenContent(
                screen = hostedScreen,
                modifier = Modifier.fillMaxSize(),
            )
            host.dayCompletionBanner?.let { day ->
                val navigationBarPadding = WindowInsets.navigationBars
                    .asPaddingValues()
                    .calculateBottomPadding()
                RootDayCompletionBanner.Content(
                    day = day,
                    onDismissRequest = hostedScreen.screen::onDayCompletionBannerDismissed,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = BANNER_HORIZONTAL_PADDING.dp)
                        .padding(
                            bottom = maxOf(
                                host.bottomBarHeightPoints.dp,
                                navigationBarPadding,
                            ) + BANNER_BOTTOM_SPACING.dp,
                        ),
                )
            }
        }
    }

    @Composable
    private fun NativeListeningPlayerContent() {
        val screen = rememberNativeScreen(key = LISTENING_PLAYER_KEY) { screenFactory.createListeningPlayerScreen() }
        // Why: the sheet scene keeps the entry until the native sheet has slid away, as it does for a Compose sheet.
        SheetExitAnimationEffect(
            animateOut = {
                suspendCancellableCoroutine { continuation ->
                    screen.dismissSheet {
                        if (continuation.isActive) continuation.resume(Unit)
                    }
                }
            },
            animateBackIn = { screen.presentSheet() },
        )
        // Why: the view only presents the sheet over the whole window, so it takes no room nor touches of its own.
        NativeScreenContent(
            screen = screen,
            modifier = Modifier.size(1.dp),
        )
    }

    @Composable
    private fun NativeVerseSelectionContent() {
        val hostedScreen = rememberNativeScreen(key = VERSE_SELECTION_KEY) {
            val host = NativeVerseSelectionHost()
            HostedVerseSelectionScreen(
                host = host,
                screen = screenFactory.createVerseSelectionScreen(host),
            )
        }
        val isWide = LocalIsWideLayout.current
        LaunchedEffect(hostedScreen, isWide) {
            hostedScreen.screen.onWideLayoutChange(isWide)
        }
        // Why: one call for both layouts, so a width change resizes the hosted view instead of hosting it again.
        BoxWithConstraints(modifier = if (isWide) Modifier.fillMaxSize() else Modifier.fillMaxWidth()) {
            val panelModifier = if (isWide) {
                Modifier.fillMaxSize()
            } else {
                // Why: at least a point until SwiftUI reports its height, so the hosted view is laid out to measure.
                Modifier.fillMaxWidth().height(
                    hostedScreen.host.panelHeightPoints.dp.coerceIn(
                        minimumValue = MIN_PANEL_HEIGHT.dp,
                        maximumValue = maxHeight * NARROW_PANEL_MAX_HEIGHT_FRACTION,
                    ),
                )
            }
            NativeScreenContent(
                screen = hostedScreen,
                modifier = panelModifier,
            )
        }
    }

    private companion object {
        const val LISTENING_PLAYER_KEY = "native_listening_player_screen"
        const val DAY_KEY = "native_day_screen"
        const val PAYWALL_KEY = "native_paywall_screen"
        const val READ_KEY = "native_read_screen"
        const val BANNER_HORIZONTAL_PADDING = 12
        const val BANNER_BOTTOM_SPACING = 12
        const val VERSE_SELECTION_KEY = "native_verse_selection_screen"
        const val MIN_PANEL_HEIGHT = 1
        const val NARROW_PANEL_MAX_HEIGHT_FRACTION = 0.9f
    }
}

// Why: keeps the host beside the screen in the entry's ViewModelStore, so both live exactly as long as the entry.
private class HostedReadScreen(
    val host: NativeReadHost,
    val screen: NativeReadScreen,
) : NativeScreen by screen

// Why: keeps the host beside the panel in the entry's ViewModelStore, so both live exactly as long as the entry.
private class HostedVerseSelectionScreen(
    val host: NativeVerseSelectionHost,
    val screen: NativeVerseSelectionScreen,
) : NativeScreen by screen
