package com.quare.bibleplanner.nativeui

import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.route.AppLanguageNavRoute
import com.quare.bibleplanner.core.model.route.ContactSupportNavRoute
import com.quare.bibleplanner.core.model.route.DayReadingCompleteNavRoute
import com.quare.bibleplanner.core.model.route.InAppUpdateNavRoute
import com.quare.bibleplanner.core.model.route.ReaderAppearanceNavRoute
import com.quare.bibleplanner.core.model.route.ThemeNavRoute
import com.quare.bibleplanner.core.model.route.getSheetPane

// Why: the sheet routes drawn in SwiftUI, apart from IosNativeEntryProvider so each new sheet is one line here.
internal class IosNativeSheetEntries(
    private val screenFactory: NativeScreenFactory,
) {
    private val sheets: Map<NavKey, () -> NativeSheetScreen> = mapOf(
        ThemeNavRoute to screenFactory::createThemeSelectionScreen,
        AppLanguageNavRoute to screenFactory::createAppLanguageScreen,
        ContactSupportNavRoute to screenFactory::createContactSupportScreen,
        ReaderAppearanceNavRoute to screenFactory::createReaderAppearanceScreen,
    )

    fun entryFor(key: NavKey): NavEntry<NavKey>? {
        val createScreen = findScreen(key) ?: return null
        // Why: the sheet metadata keeps the route an overlay scene, so the screens below it stay drawn.
        return NavEntry(
            key = key,
            metadata = getSheetPane(),
        ) {
            NativeSheetContent(
                route = key,
                createScreen = createScreen,
                isNativeSheet = { route -> findScreen(route) != null },
            )
        }
    }

    private fun findScreen(key: NavKey): (() -> NativeSheetScreen)? = sheets[key] ?: findRouteWithArgumentsScreen(key)

    // Why: a route that carries arguments isn't one map key, so its screen is built from the route itself.
    private fun findRouteWithArgumentsScreen(key: NavKey): (() -> NativeSheetScreen)? = when (key) {
        is DayReadingCompleteNavRoute -> {
            { screenFactory.createDayReadingCompleteScreen(key) }
        }

        is InAppUpdateNavRoute -> {
            { screenFactory.createInAppUpdateScreen(key) }
        }

        else -> null
    }
}
