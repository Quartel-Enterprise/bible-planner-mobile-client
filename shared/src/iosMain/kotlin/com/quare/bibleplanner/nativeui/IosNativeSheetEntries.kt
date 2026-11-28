package com.quare.bibleplanner.nativeui

import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.AddNotesFreeWarningNavRoute
import com.quare.bibleplanner.core.model.route.AppLanguageNavRoute
import com.quare.bibleplanner.core.model.route.CongratsNavRoute
import com.quare.bibleplanner.core.model.route.ContactSupportNavRoute
import com.quare.bibleplanner.core.model.route.DonationNavRoute
import com.quare.bibleplanner.core.model.route.PaywallTeaserNavRoute
import com.quare.bibleplanner.core.model.route.PixQrNavRoute
import com.quare.bibleplanner.core.model.route.StudyUnlockNavRoute
import com.quare.bibleplanner.core.model.route.SubscriptionDetailsNavRoute
import com.quare.bibleplanner.core.model.route.ThemeNavRoute
import com.quare.bibleplanner.core.model.route.getSheetPane
import org.koin.compose.koinInject

// Why: the sheet and dialog routes drawn in SwiftUI, apart from IosNativeEntryProvider so each new one is a line here.
internal class IosNativeSheetEntries(
    private val screenFactory: NativeScreenFactory,
) {
    fun entryFor(key: NavKey): NavEntry<NavKey>? {
        val createScreen = findScreenFor(key) ?: return null
        // Why: the sheet metadata keeps the route an overlay scene, so the screens below it stay drawn.
        return NavEntry(
            key = key,
            metadata = getSheetPane(),
        ) {
            val navigator = koinInject<Navigator>()
            NativeSheetContent(
                route = key,
                createScreen = { createScreen(navigator) },
                isNativeSheet = ::isNativeSheet,
            )
        }
    }

    private fun isNativeSheet(key: NavKey): Boolean = findScreenFor(key) != null

    // Why: routes with arguments are data classes, so they are matched by type rather than looked up by value.
    private fun findScreenFor(key: NavKey): ((Navigator) -> NativeSheetScreen)? = when (key) {
        ThemeNavRoute -> { _ -> screenFactory.createThemeSelectionScreen() }

        AppLanguageNavRoute -> { _ -> screenFactory.createAppLanguageScreen() }

        ContactSupportNavRoute -> { _ -> screenFactory.createContactSupportScreen() }

        is PaywallTeaserNavRoute -> { _ -> screenFactory.createPaywallTeaserScreen(key) }

        is StudyUnlockNavRoute -> { _ -> screenFactory.createStudyUnlockScreen(key) }

        is AddNotesFreeWarningNavRoute -> { _ -> screenFactory.createAddNotesFreeWarningScreen(key) }

        CongratsNavRoute -> { _ -> screenFactory.createCongratsScreen() }

        // Why: its ViewModel only reads the subscription, so the screen closes itself like the Compose entry does.
        SubscriptionDetailsNavRoute -> { navigator ->
            screenFactory.createSubscriptionDetailsScreen(close = navigator::navigateBack)
        }

        DonationNavRoute -> { _ -> screenFactory.createDonationScreen() }

        PixQrNavRoute -> { _ -> screenFactory.createPixQrScreen() }

        else -> null
    }
}
