package com.quare.bibleplanner.nativeui

import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.route.AccountDetailsNavRoute
import com.quare.bibleplanner.core.model.route.AppLanguageNavRoute
import com.quare.bibleplanner.core.model.route.ContactSupportNavRoute
import com.quare.bibleplanner.core.model.route.DayReadingCompleteNavRoute
import com.quare.bibleplanner.core.model.route.DeleteAccountNavRoute
import com.quare.bibleplanner.core.model.route.DeleteAllProgressNavRoute
import com.quare.bibleplanner.core.model.route.EditNameNavRoute
import com.quare.bibleplanner.core.model.route.EditPhotoSourceNavRoute
import com.quare.bibleplanner.core.model.route.EditProfileNavRoute
import com.quare.bibleplanner.core.model.route.InAppUpdateNavRoute
import com.quare.bibleplanner.core.model.route.LogoutNavRoute
import com.quare.bibleplanner.core.model.route.ReaderAppearanceNavRoute
import com.quare.bibleplanner.core.model.route.RenameDeviceNavRoute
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
        AccountDetailsNavRoute to screenFactory::createAccountDetailsScreen,
        EditProfileNavRoute to screenFactory::createEditProfileScreen,
        EditPhotoSourceNavRoute to screenFactory::createEditPhotoSourceScreen,
        DeleteAccountNavRoute to screenFactory::createDeleteAccountScreen,
        // Why: the shared UI draws these as dialogs; Swift shows them as alerts the same way, over the screens below.
        EditNameNavRoute to screenFactory::createEditNameScreen,
        LogoutNavRoute to screenFactory::createLogoutScreen,
        DeleteAllProgressNavRoute to screenFactory::createDeleteProgressScreen,
        ReaderAppearanceNavRoute to screenFactory::createReaderAppearanceScreen,
    )

    fun entryFor(key: NavKey): NavEntry<NavKey>? {
        val createScreen = findScreenFactoryOrNull(key) ?: return null
        // Why: the sheet metadata keeps the route an overlay scene, so the screens below it stay drawn.
        return NavEntry(
            key = key,
            metadata = getSheetPane(),
        ) {
            NativeSheetContent(
                route = key,
                createScreen = createScreen,
                isNativeSheet = { route -> findScreenFactoryOrNull(route) != null },
            )
        }
    }

    // Why: a route that carries values can't be a key of the map, which matches routes by equality.
    private fun findScreenFactoryOrNull(key: NavKey): (() -> NativeSheetScreen)? {
        val screenFactoryForRoute = sheets[key]
        return when {
            screenFactoryForRoute != null -> screenFactoryForRoute
            key is RenameDeviceNavRoute -> createRenameDeviceScreenFactory(key)
            key is DayReadingCompleteNavRoute -> createDayReadingCompleteScreenFactory(key)
            key is InAppUpdateNavRoute -> createInAppUpdateScreenFactory(key)
            else -> null
        }
    }

    private fun createRenameDeviceScreenFactory(route: RenameDeviceNavRoute): () -> NativeSheetScreen = {
        screenFactory.createRenameDeviceScreen(route)
    }

    private fun createDayReadingCompleteScreenFactory(route: DayReadingCompleteNavRoute): () -> NativeSheetScreen = {
        screenFactory.createDayReadingCompleteScreen(route)
    }

    private fun createInAppUpdateScreenFactory(route: InAppUpdateNavRoute): () -> NativeSheetScreen = {
        screenFactory.createInAppUpdateScreen(route)
    }
}
