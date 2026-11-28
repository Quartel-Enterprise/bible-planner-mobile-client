package com.quare.bibleplanner.nativeui

import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.AccountDetailsNavRoute
import com.quare.bibleplanner.core.model.route.AddNotesFreeWarningNavRoute
import com.quare.bibleplanner.core.model.route.AppLanguageNavRoute
import com.quare.bibleplanner.core.model.route.CongratsNavRoute
import com.quare.bibleplanner.core.model.route.ContactSupportNavRoute
import com.quare.bibleplanner.core.model.route.DeleteAccountNavRoute
import com.quare.bibleplanner.core.model.route.DeleteAllProgressNavRoute
import com.quare.bibleplanner.core.model.route.DeleteHighlightColorNavRoute
import com.quare.bibleplanner.core.model.route.DonationNavRoute
import com.quare.bibleplanner.core.model.route.EditNameNavRoute
import com.quare.bibleplanner.core.model.route.EditPhotoSourceNavRoute
import com.quare.bibleplanner.core.model.route.EditProfileNavRoute
import com.quare.bibleplanner.core.model.route.LogoutNavRoute
import com.quare.bibleplanner.core.model.route.PaywallTeaserNavRoute
import com.quare.bibleplanner.core.model.route.PixQrNavRoute
import com.quare.bibleplanner.core.model.route.RenameDeviceNavRoute
import com.quare.bibleplanner.core.model.route.ShareVerseNavRoute
import com.quare.bibleplanner.core.model.route.StudyUnlockNavRoute
import com.quare.bibleplanner.core.model.route.SubscriptionDetailsNavRoute
import com.quare.bibleplanner.core.model.route.ThemeNavRoute
import com.quare.bibleplanner.core.model.route.getSheetPane
import org.koin.compose.koinInject

// Why: the sheet and dialog routes drawn in SwiftUI, apart from IosNativeEntryProvider so each new one is a line here.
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
        CongratsNavRoute to screenFactory::createCongratsScreen,
        DonationNavRoute to screenFactory::createDonationScreen,
        PixQrNavRoute to screenFactory::createPixQrScreen,
        // Why: the shared UI draws these as dialogs; Swift shows them as alerts the same way, over the screens below.
        EditNameNavRoute to screenFactory::createEditNameScreen,
        LogoutNavRoute to screenFactory::createLogoutScreen,
        DeleteAllProgressNavRoute to screenFactory::createDeleteProgressScreen,
    )

    fun entryFor(key: NavKey): NavEntry<NavKey>? {
        val createScreen = findScreenFactoryOrNull(key) ?: return null
        // Why: the sheet metadata keeps the route an overlay scene, so the screens below it stay drawn.
        return NavEntry(
            key = key,
            metadata = getSheetPane(),
        ) {
            val navigator = koinInject<Navigator>()
            NativeSheetContent(
                route = key,
                createScreen = { createScreen(navigator) },
                isNativeSheet = { route -> findScreenFactoryOrNull(route) != null },
            )
        }
    }

    // Why: a route that carries values can't be a key of the map, which matches routes by equality.
    private fun findScreenFactoryOrNull(key: NavKey): ((Navigator) -> NativeSheetScreen)? {
        val screenFactoryForRoute = sheets[key]
        return if (screenFactoryForRoute != null) {
            { _ -> screenFactoryForRoute() }
        } else {
            findRouteScreenFactoryOrNull(key)
        }
    }

    private fun findRouteScreenFactoryOrNull(key: NavKey): ((Navigator) -> NativeSheetScreen)? = when (key) {
        // Why: its ViewModel only reads the subscription, so the screen closes itself like the Compose entry does.
        SubscriptionDetailsNavRoute -> { navigator ->
            screenFactory.createSubscriptionDetailsScreen(close = navigator::navigateBack)
        }

        is RenameDeviceNavRoute -> { _ -> screenFactory.createRenameDeviceScreen(key) }

        is PaywallTeaserNavRoute -> { _ -> screenFactory.createPaywallTeaserScreen(key) }

        is StudyUnlockNavRoute -> { _ -> screenFactory.createStudyUnlockScreen(key) }

        // Why: the shared UI draws it as a dialog; Swift shows it as a system alert.
        is AddNotesFreeWarningNavRoute -> { _ -> screenFactory.createAddNotesFreeWarningScreen(key) }

        // Why: the shared UI draws it as a dialog; Swift shows it as a system alert.
        is DeleteHighlightColorNavRoute -> { _ -> screenFactory.createDeleteHighlightColorScreen(key) }

        /*
         * Why: only the first step; the image composer it opens (ShareVerseImageNavRoute) stays in Compose, since
         * its card is a Compose drawing captured to a PNG, so this sheet steps aside while the composer shows.
         */
        is ShareVerseNavRoute -> { _ -> screenFactory.createShareVerseScreen(key) }

        else -> null
    }
}
