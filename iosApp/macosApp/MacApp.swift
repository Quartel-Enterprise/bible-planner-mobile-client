import FirebaseAnalytics
import FirebaseCore
import FirebaseRemoteConfig
import Shared
import SwiftUI
import UserNotifications

/// The native Mac app: the iOS app's SwiftUI screens and root, over the Shared framework built for macOS. Crash reports,
/// events and feature flags go through Firebase Crashlytics, Analytics and Remote Config with the iOS app's
/// `IosCrashReporter`, `IosAnalyticsService` and `IosRemoteConfigService`; AdMob has no Mac version: Kotlin binds its
/// desktop fallback (`initializeKoinForMacos`), and the screens hide what can't work here.
@main
struct MacApp: App {
    private let nativeScreenFactory: SwiftUINativeScreenFactory
    /// The menu's language, which the window follows for it as the screens follow theirs.
    @State private var localization = NativeLocalization.current()

    init() {
        #if DEBUG
        // An App Store capture's launch (capture-mac.sh) runs on a database of its own, seeded below, with Firebase
        // left off so it sends nothing (docs/store-listing-screenshots.md).
        let storeScreenshotsRun = StoreScreenshotsRun.current
        if let run = storeScreenshotsRun {
            StoreScreenshotsRun.saveLanguages()
            StoreScreenshots.shared.prepare(languageTag: run.languageTag, isDark: run.isDark, screenCode: run.screenCode)
        } else {
            StoreScreenshotsRun.restoreLanguagesIfAsked()
        }
        let firebase = storeScreenshotsRun == nil ? MacApp.configureFirebase() : nil
        #else
        let firebase = MacApp.configureFirebase()
        #endif
        // Before any window, so the screens find their ViewModels.
        MacosKoinKt.initializeKoinForMacos(
            reviewRequester: StoreKitReviewRequester(),
            crashReporter: firebase?.crashReporter,
            analyticsService: firebase?.analyticsService,
            remoteConfigDataSource: firebase?.remoteConfigService
        )
        #if DEBUG
        if storeScreenshotsRun != nil {
            StoreScreenshots.shared.seedAndOpen()
            StoreScreenshotsRun.openWindowIfLaunchedBehind()
        }
        #endif
        nativeScreenFactory = SwiftUINativeScreenFactory()
        // A download's notification shows while the app is in front too, and a tap opens the Bible versions.
        UNUserNotificationCenter.current().delegate = NotificationDelegate.shared
    }

    /// Firebase is configured from the gitignored GoogleService-Info.plist, which only a machine set up for the Mac's
    /// Firebase app has. Without it, as in a fresh checkout, the app runs with crash reporting and analytics off, and
    /// remote config read from the Supabase proxy, instead of failing in `FirebaseApp.configure()`.
    private static func configureFirebase() -> FirebaseServices? {
        guard Bundle.main.path(forResource: "GoogleService-Info", ofType: "plist") != nil else { return nil }
        FirebaseApp.configure()
        // So reports can tell Mac users apart from iOS ones, under the property the desktop app sends as "desktop".
        Analytics.setUserProperty("macos", forName: "platform")
        return FirebaseServices(
            crashReporter: IosCrashReporter(),
            analyticsService: IosAnalyticsService(),
            remoteConfigService: IosRemoteConfigService(remoteConfig: RemoteConfig.remoteConfig())
        )
    }

    var body: some Scene {
        // One window: each root hosts the shared back stack (`NativeRootNavigation`), which only one host per process
        // may follow, so a second window (File > New Window) would apply every navigation command twice.
        Window(Text(verbatim: "Bible Planner"), id: "main") {
            NativeRootView(nativeScreenFactory: nativeScreenFactory)
                .frame(minWidth: 420, minHeight: 560)
                .followingAppLanguage($localization)
                .sizingWindowForStoreScreenshots()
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

/// The Firebase services the Mac app hands Kotlin, which exist only once Firebase is configured.
private struct FirebaseServices {
    let crashReporter: IosCrashReporter
    let analyticsService: IosAnalyticsService
    let remoteConfigService: IosRemoteConfigService
}

private extension View {
    /// An App Store capture's window is always the same size, alone on the desktop (StoreScreenshotsRun.sizeWindow).
    @ViewBuilder
    func sizingWindowForStoreScreenshots() -> some View {
        #if DEBUG
        onAppear { StoreScreenshotsRun.sizeWindow() }
        #else
        self
        #endif
    }
}
