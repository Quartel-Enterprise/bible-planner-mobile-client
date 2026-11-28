package com.quare.bibleplanner.nativeui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.route.DayNavRoute
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import com.quare.bibleplanner.core.model.route.ReleaseNotesNavRoute
import com.quare.bibleplanner.core.model.route.getDayStudyMainPane
import com.quare.bibleplanner.core.navigation.NativeEntryProvider
import com.quare.bibleplanner.feature.releasenotes.presentation.nativescreen.ReleaseNotesNativeRoot
import com.quare.bibleplanner.ui.utils.LocalIsWideLayout

internal class IosNativeEntryProvider(
    private val screenFactory: NativeScreenFactory,
) : NativeEntryProvider {
    private val sheetEntries = IosNativeSheetEntries(screenFactory)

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

    private companion object {
        const val DAY_KEY = "native_day_screen"
        const val PAYWALL_KEY = "native_paywall_screen"
    }
}
