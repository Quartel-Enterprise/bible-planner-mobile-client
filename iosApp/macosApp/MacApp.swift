import FirebaseCore
import Shared
import SwiftUI
import UserNotifications

/// The native Mac app: the iOS app's SwiftUI screens and root, over the Shared framework built for macOS. Crash reports
/// go to Firebase Crashlytics through the iOS app's `IosCrashReporter`; the other Firebase SDKs and AdMob have no Mac
/// version yet: Kotlin binds its desktop fallbacks for them (`initializeKoinForMacos`), and the screens hide what can't
/// work here.
@main
struct MacApp: App {
    private let nativeScreenFactory: SwiftUINativeScreenFactory
    /// The menu's language, which the window follows for it as the screens follow theirs.
    @State private var localization = NativeLocalization.current()

    init() {
        // Before any window, so the screens find their ViewModels.
        MacosKoinKt.initializeKoinForMacos(
            reviewRequester: StoreKitReviewRequester(),
            crashReporter: MacApp.makeCrashReporter()
        )
        nativeScreenFactory = SwiftUINativeScreenFactory()
        // A download's notification shows while the app is in front too, and a tap opens the Bible versions.
        UNUserNotificationCenter.current().delegate = NotificationDelegate.shared
    }

    /// Crashlytics needs Firebase configured from the gitignored GoogleService-Info.plist, which only a machine set up
    /// for the Mac's Firebase app has. Without it, as in a fresh checkout, the app runs with crash reporting off instead of failing in
    /// `FirebaseApp.configure()`.
    private static func makeCrashReporter() -> CrashReporter? {
        guard Bundle.main.path(forResource: "GoogleService-Info", ofType: "plist") != nil else { return nil }
        FirebaseApp.configure()
        return IosCrashReporter()
    }

    var body: some Scene {
        // One window: each root hosts the shared back stack (`NativeRootNavigation`), which only one host per process
        // may follow, so a second window (File > New Window) would apply every navigation command twice.
        Window(Text(verbatim: "Bible Planner"), id: "main") {
            NativeRootView(nativeScreenFactory: nativeScreenFactory)
                .frame(minWidth: 420, minHeight: 560)
                .followingAppLanguage($localization)
        }
        .commands {
            CommandGroup(before: .sidebar) {
                Button(localization.text("back", table: "Read")) {
                    NotificationCenter.default.post(name: .nativeRootGoBack, object: nil)
                }
                .keyboardShortcut("[", modifiers: .command)
            }
        }
    }
}
