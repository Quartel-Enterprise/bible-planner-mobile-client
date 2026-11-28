package com.quare.bibleplanner.nativeui

import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.route.AppLanguageNavRoute
import com.quare.bibleplanner.core.model.route.BibleVersionSelectorRoute
import com.quare.bibleplanner.core.model.route.ContactSupportNavRoute
import com.quare.bibleplanner.core.model.route.EditPlanStartDateNavRoute
import com.quare.bibleplanner.core.model.route.LoginNavRoute
import com.quare.bibleplanner.core.model.route.LoginSyncNudgeNavRoute
import com.quare.bibleplanner.core.model.route.LoginWarningNavRoute
import com.quare.bibleplanner.core.model.route.NotificationPermissionNavRoute
import com.quare.bibleplanner.core.model.route.PendingBibleUpdatesNavRoute
import com.quare.bibleplanner.core.model.route.StudySuggestionNavRoute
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
        BibleVersionSelectorRoute to screenFactory::createBibleVersionScreen,
        PendingBibleUpdatesNavRoute to screenFactory::createPendingBibleUpdatesScreen,
        StudySuggestionNavRoute to screenFactory::createStudySuggestionScreen,
        // Why: dialog routes whose UIKit alert or sheet is presented the same way, as an overlay that draws nothing.
        NotificationPermissionNavRoute to screenFactory::createNotificationPermissionScreen,
        EditPlanStartDateNavRoute to screenFactory::createEditPlanStartDateScreen,
        LoginSyncNudgeNavRoute to screenFactory::createLoginSyncNudgeScreen,
    )

    fun entryFor(key: NavKey): NavEntry<NavKey>? {
        if (key is LoginNavRoute) return createLoginEntry(key)
        val createScreen = sheets[key] ?: findRouteSheet(key) ?: return null
        // Why: the sheet metadata keeps the route an overlay scene, so the screens below it stay drawn.
        return NavEntry(
            key = key,
            metadata = getSheetPane(),
        ) {
            NativeSheetContent(
                route = key,
                createScreen = createScreen,
                isNativeSheet = ::isNativeSheet,
            )
        }
    }

    private fun isNativeSheet(key: NavKey): Boolean =
        key is LoginNavRoute || key in sheets || findRouteSheet(key) != null

    // Why: a route that carries arguments is a new key each time, so it can't be looked up in the map.
    private fun findRouteSheet(key: NavKey): (() -> NativeSheetScreen)? = if (key is LoginWarningNavRoute) {
        { screenFactory.createLoginWarningScreen(key) }
    } else {
        null
    }

    private fun createLoginEntry(route: LoginNavRoute): NavEntry<NavKey> = NavEntry<NavKey>(
        key = route,
        metadata = getSheetPane(),
    ) {
        NativeLoginContent(
            route = route,
            createScreen = { screenFactory.createLoginScreen(route) },
            isNativeSheet = ::isNativeSheet,
        )
    }
}
