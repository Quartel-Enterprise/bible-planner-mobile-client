package com.quare.bibleplanner.nativeui

import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.route.getSheetPane

// Why: the Compose root's entry for a route drawn as a SwiftUI sheet; the SwiftUI roots present the sheet themselves.
internal fun NativeSheetEntries.entryFor(key: NavKey): NavEntry<NavKey>? {
    val createScreen = findScreenFactoryOrNull(key) ?: return null
    // Why: the sheet metadata keeps the route an overlay scene, so the screens below it stay drawn.
    return NavEntry(
        key = key,
        metadata = getSheetPane(),
    ) {
        NativeSheetContent(
            route = key,
            createScreen = createScreen,
            isNativeSheet = this::hasSheet,
        )
    }
}
