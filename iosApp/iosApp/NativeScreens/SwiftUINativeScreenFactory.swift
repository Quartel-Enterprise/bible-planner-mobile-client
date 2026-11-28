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
}
