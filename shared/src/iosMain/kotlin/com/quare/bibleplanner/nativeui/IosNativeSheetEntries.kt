package com.quare.bibleplanner.nativeui

import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.route.AccountDetailsNavRoute
import com.quare.bibleplanner.core.model.route.AddNotesFreeWarningNavRoute
import com.quare.bibleplanner.core.model.route.AppLanguageNavRoute
import com.quare.bibleplanner.core.model.route.BibleVersionSelectorRoute
import com.quare.bibleplanner.core.model.route.CongratsNavRoute
import com.quare.bibleplanner.core.model.route.ContactSupportNavRoute
import com.quare.bibleplanner.core.model.route.DayReadingCompleteNavRoute
import com.quare.bibleplanner.core.model.route.DeleteAccountNavRoute
import com.quare.bibleplanner.core.model.route.DeleteAllProgressNavRoute
import com.quare.bibleplanner.core.model.route.DeleteHighlightColorNavRoute
import com.quare.bibleplanner.core.model.route.DeleteNotesRoute
import com.quare.bibleplanner.core.model.route.DeleteVersionNavRoute
import com.quare.bibleplanner.core.model.route.DonationNavRoute
import com.quare.bibleplanner.core.model.route.EditNameNavRoute
import com.quare.bibleplanner.core.model.route.EditPhotoSourceNavRoute
import com.quare.bibleplanner.core.model.route.EditPlanStartDateNavRoute
import com.quare.bibleplanner.core.model.route.EditProfileNavRoute
import com.quare.bibleplanner.core.model.route.ExpandedPhotoNavRoute
import com.quare.bibleplanner.core.model.route.InAppUpdateNavRoute
import com.quare.bibleplanner.core.model.route.LoginNavRoute
import com.quare.bibleplanner.core.model.route.LoginSyncNudgeNavRoute
import com.quare.bibleplanner.core.model.route.LoginWarningNavRoute
import com.quare.bibleplanner.core.model.route.LogoutNavRoute
import com.quare.bibleplanner.core.model.route.NotificationPermissionNavRoute
import com.quare.bibleplanner.core.model.route.PaywallTeaserNavRoute
import com.quare.bibleplanner.core.model.route.PendingBibleUpdatesNavRoute
import com.quare.bibleplanner.core.model.route.PixQrNavRoute
import com.quare.bibleplanner.core.model.route.ReaderAppearanceNavRoute
import com.quare.bibleplanner.core.model.route.RenameDeviceNavRoute
import com.quare.bibleplanner.core.model.route.ShareVerseImageNavRoute
import com.quare.bibleplanner.core.model.route.ShareVerseNavRoute
import com.quare.bibleplanner.core.model.route.StudySuggestionNavRoute
import com.quare.bibleplanner.core.model.route.StudyUnlockNavRoute
import com.quare.bibleplanner.core.model.route.SubscriptionDetailsNavRoute
import com.quare.bibleplanner.core.model.route.ThemeNavRoute
import com.quare.bibleplanner.core.model.route.VerseNoteNavRoute
import com.quare.bibleplanner.core.model.route.getSheetPane

// Why: the sheet and dialog routes drawn in SwiftUI, apart from IosNativeEntryProvider so each new one is a line here.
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
        AccountDetailsNavRoute to screenFactory::createAccountDetailsScreen,
        EditProfileNavRoute to screenFactory::createEditProfileScreen,
        EditPhotoSourceNavRoute to screenFactory::createEditPhotoSourceScreen,
        DeleteAccountNavRoute to screenFactory::createDeleteAccountScreen,
        CongratsNavRoute to screenFactory::createCongratsScreen,
        DonationNavRoute to screenFactory::createDonationScreen,
        PixQrNavRoute to screenFactory::createPixQrScreen,
        SubscriptionDetailsNavRoute to screenFactory::createSubscriptionDetailsScreen,
        ReaderAppearanceNavRoute to screenFactory::createReaderAppearanceScreen,
        // Why: the shared UI draws these as dialogs; Swift shows them as alerts or small sheets over the screens below.
        NotificationPermissionNavRoute to screenFactory::createNotificationPermissionScreen,
        EditPlanStartDateNavRoute to screenFactory::createEditPlanStartDateScreen,
        LoginSyncNudgeNavRoute to screenFactory::createLoginSyncNudgeScreen,
        EditNameNavRoute to screenFactory::createEditNameScreen,
        LogoutNavRoute to screenFactory::createLogoutScreen,
        DeleteAllProgressNavRoute to screenFactory::createDeleteProgressScreen,
        // Why: the shared UI draws it as a full screen dialog; Swift shows it as a clear layer over the screens below.
        ExpandedPhotoNavRoute to screenFactory::createExpandedPhotoScreen,
    )

    fun entryFor(key: NavKey): NavEntry<NavKey>? {
        if (key is LoginNavRoute) return createLoginEntry(key)
        val createScreen = findScreenFactoryOrNull(key) ?: return null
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

    private fun isNativeSheet(key: NavKey): Boolean = key is LoginNavRoute || findScreenFactoryOrNull(key) != null

    // Why: the SwiftUI root presents these sheets itself; the login isn't one, since it needs a composition.
    fun createSheetOrNull(key: NavKey): NativeSheetScreen? = findScreenFactoryOrNull(key)?.invoke()

    fun hasSheet(key: NavKey): Boolean = findScreenFactoryOrNull(key) != null

    // Why: a route that carries values can't be a key of the map, which matches routes by equality.
    private fun findScreenFactoryOrNull(key: NavKey): (() -> NativeSheetScreen)? =
        sheets[key] ?: findRouteScreenFactoryOrNull(key)

    private fun findRouteScreenFactoryOrNull(key: NavKey): (() -> NativeSheetScreen)? = when (key) {
        is RenameDeviceNavRoute -> { -> screenFactory.createRenameDeviceScreen(key) }

        is LoginWarningNavRoute -> { -> screenFactory.createLoginWarningScreen(key) }

        is PaywallTeaserNavRoute -> { -> screenFactory.createPaywallTeaserScreen(key) }

        is StudyUnlockNavRoute -> { -> screenFactory.createStudyUnlockScreen(key) }

        // Why: the shared UI draws it as a dialog; Swift shows it as a system alert.
        is AddNotesFreeWarningNavRoute -> { -> screenFactory.createAddNotesFreeWarningScreen(key) }

        // Why: the shared UI draws it as a dialog; Swift shows it as a system alert.
        is DeleteHighlightColorNavRoute -> { -> screenFactory.createDeleteHighlightColorScreen(key) }

        // Why: the shared UI draws these as dialogs; Swift shows them as system alerts.
        is DeleteNotesRoute -> { -> screenFactory.createDeleteNotesScreen(key) }

        is DeleteVersionNavRoute -> { -> screenFactory.createDeleteVersionScreen(key) }

        is ShareVerseNavRoute -> { -> screenFactory.createShareVerseScreen(key) }

        // Why: the composer draws and renders its card in SwiftUI, so it stacks on the first step's sheet.
        is ShareVerseImageNavRoute -> { -> screenFactory.createShareVerseImageScreen(key) }

        is DayReadingCompleteNavRoute -> { -> screenFactory.createDayReadingCompleteScreen(key) }

        is InAppUpdateNavRoute -> { -> screenFactory.createInAppUpdateScreen(key) }

        is VerseNoteNavRoute -> { -> screenFactory.createVerseNoteScreen(key) }

        else -> null
    }

    // Why: the login entry also remembers compose-auth's sign-in states, which the SwiftUI sheet starts from.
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
