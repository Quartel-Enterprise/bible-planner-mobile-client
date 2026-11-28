package com.quare.bibleplanner.nativeui

import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.route.AppLanguageNavRoute
import com.quare.bibleplanner.core.model.route.ContactSupportNavRoute
import com.quare.bibleplanner.core.model.route.ThemeNavRoute
import com.quare.bibleplanner.core.model.route.getSheetPane

// Why: the sheet routes drawn in SwiftUI, apart from IosNativeEntryProvider so each new sheet is one line here.
internal class IosNativeSheetEntries(
    screenFactory: NativeScreenFactory,
) {
    private val sheets: Map<NavKey, () -> NativeSheetScreen> = mapOf(
        ThemeNavRoute to screenFactory::createThemeSelectionScreen,
        AppLanguageNavRoute to screenFactory::createAppLanguageScreen,
        ContactSupportNavRoute to screenFactory::createContactSupportScreen,
    )

    fun entryFor(key: NavKey): NavEntry<NavKey>? {
        val createScreen = sheets[key] ?: return null
        // Why: the sheet metadata keeps the route an overlay scene, so the screens below it stay drawn.
        return NavEntry(
            key = key,
            metadata = getSheetPane(),
        ) {
            NativeSheetContent(
                route = key,
                createScreen = createScreen,
                isNativeSheet = sheets::containsKey,
            )
        }
    }
}
