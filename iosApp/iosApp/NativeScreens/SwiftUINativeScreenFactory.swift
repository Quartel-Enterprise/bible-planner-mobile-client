import Shared

/// Builds the screens Kotlin draws in SwiftUI; each one owns its ViewModel through a `ViewModelHolder`.
final class SwiftUINativeScreenFactory: NativeScreenFactory {
    func createReadingPlanScreen() -> any NativeScreen {
        SwiftUIReadingPlanScreen()
    }

    func createBooksScreen() -> any NativeScreen {
        SwiftUIBooksScreen()
    }

    func createDayScreen(route: DayNavRoute) -> any NativeDayScreen {
        SwiftUIDayScreen(route: route)
    }

    func createReadScreen(route: ReadNavRoute, host: NativeReadHost) -> any NativeReadScreen {
        SwiftUIReadScreen(route: route, host: host)
    }

    func createListeningPlayerScreen() -> any NativeListeningPlayerScreen {
        SwiftUIListeningPlayerScreen()
    }

    func createProfileScreen() -> any NativeScreen {
        ProfileScreens.profile()
    }

    func createThemeSelectionScreen() -> any NativeSheetScreen {
        ProfileScreens.themeSelection()
    }

    func createAppLanguageScreen() -> any NativeSheetScreen {
        ProfileScreens.appLanguage()
    }

    func createContactSupportScreen() -> any NativeSheetScreen {
        ProfileScreens.contactSupport()
    }

    func createPaywallScreen(route: PaywallNavRoute) -> any NativeScreen {
        ProScreens.paywall(route: route)
    }

    func createPaywallTeaserScreen(route: PaywallTeaserNavRoute) -> any NativeSheetScreen {
        ProScreens.paywallTeaser(route: route)
    }

    func createStudyUnlockScreen(route: StudyUnlockNavRoute) -> any NativeSheetScreen {
        ProScreens.studyUnlock(route: route)
    }

    func createAddNotesFreeWarningScreen(route: AddNotesFreeWarningNavRoute) -> any NativeSheetScreen {
        ProScreens.addNotesFreeWarning(route: route)
    }

    func createCongratsScreen() -> any NativeSheetScreen {
        ProScreens.congrats()
    }

    func createSubscriptionDetailsScreen(close: @escaping () -> Void) -> any NativeSheetScreen {
        ProScreens.subscriptionDetails(close: close)
    }

    func createDonationScreen() -> any NativeSheetScreen {
        DonationScreens.donation()
    }

    func createPixQrScreen() -> any NativeSheetScreen {
        DonationScreens.pixQr()
    }

    func createAccountDetailsScreen() -> any NativeSheetScreen {
        AccountScreens.accountDetails()
    }

    func createRenameDeviceScreen(route: RenameDeviceNavRoute) -> any NativeSheetScreen {
        AccountScreens.renameDevice(route: route)
    }

    func createEditProfileScreen() -> any NativeSheetScreen {
        AccountScreens.editProfile()
    }

    func createEditNameScreen() -> any NativeSheetScreen {
        AccountScreens.editName()
    }

    func createEditPhotoSourceScreen() -> any NativeSheetScreen {
        AccountScreens.editPhotoSource()
    }

    func createLogoutScreen() -> any NativeSheetScreen {
        AccountScreens.logout()
    }

    func createDeleteAccountScreen() -> any NativeSheetScreen {
        AccountScreens.deleteAccount()
    }

    func createDeleteProgressScreen() -> any NativeSheetScreen {
        AccountScreens.deleteProgress()
    }

    func createReaderAppearanceScreen() -> any NativeReaderAppearanceScreen {
        SwiftUIReaderAppearanceScreen()
    }

    func createBookDetailsScreen(route: BookDetailsNavRoute) -> any NativeScreen {
        SwiftUIBookDetailsScreen(route: route)
    }

    func createDayReadingCompleteScreen(route: DayReadingCompleteNavRoute) -> any NativeSheetScreen {
        DayReadingCompleteScreens.dayReadingComplete(route: route)
    }

    func createInAppUpdateScreen(route: InAppUpdateNavRoute) -> any NativeSheetScreen {
        InAppUpdateScreens.inAppUpdate(route: route)
    }
}
