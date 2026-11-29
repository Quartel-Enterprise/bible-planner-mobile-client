package com.quare.bibleplanner.nativeui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.core.navigation.NativeDayStudyBackgroundOverlay
import com.quare.bibleplanner.feature.daystudy.presentation.component.DayStudyBackgroundCardLayout
import com.quare.bibleplanner.ui.utils.HideMainFabEffect
import com.quare.bibleplanner.ui.utils.bottomPadding
import com.quare.bibleplanner.ui.utils.mainContentBottomInsetPx

/*
 * Why: the SwiftUI card that follows the day studies generating in the background, placed where the shared overlay
 * puts its card: at the bottom right on wide windows, and above the tab bar across the width on narrow ones.
 */
internal class IosDayStudyBackgroundOverlay(
    private val screenFactory: NativeScreenFactory,
) : NativeDayStudyBackgroundOverlay {
    @Composable
    override fun Content(isWide: Boolean) {
        val hostedScreen = rememberNativeScreen(key = KEY) {
            val host = NativeOverlayCardHost()
            HostedOverlayCardScreen(
                host = host,
                screen = screenFactory.createDayStudyBackgroundGenerationScreen(host),
            )
        }
        val host = hostedScreen.host
        if (!host.isHosted) return
        HideMainFabEffect()
        val bottomInsetPx = mainContentBottomInsetPx()
        Box(modifier = Modifier.fillMaxSize()) {
            val placement = if (isWide) {
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(DayStudyBackgroundCardLayout.WIDE_EDGE_PADDING_DP.dp)
                    .width(DayStudyBackgroundCardLayout.WIDE_CARD_WIDTH_DP.dp)
            } else {
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = DayStudyBackgroundCardLayout.NARROW_HORIZONTAL_PADDING_DP.dp)
                    .bottomPadding(heightPx = bottomInsetPx)
                    .padding(bottom = DayStudyBackgroundCardLayout.NARROW_BOTTOM_PADDING_DP.dp)
            }
            NativeScreenContent(
                screen = hostedScreen,
                // Why: at least a point until SwiftUI reports its height, so the hosted view is laid out to measure.
                modifier = placement.height(host.heightPoints.dp.coerceAtLeast(MIN_HEIGHT.dp)),
            )
        }
    }

    private companion object {
        const val KEY = "native_day_study_background_generation"
        const val MIN_HEIGHT = 1
    }
}

// Why: keeps the host beside the card in the root's ViewModelStore, so both live as long as the root.
private class HostedOverlayCardScreen(
    val host: NativeOverlayCardHost,
    screen: NativeScreen,
) : NativeScreen by screen
