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
}
