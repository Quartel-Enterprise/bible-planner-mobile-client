import SwiftUI
import FirebaseCore
import FirebaseRemoteConfig
import GoogleSignIn
import UserNotifications
import Shared

@main
enum AppEntry {
    static func main() {
        // Why: as the host of the screenshot tests, the app starts none of its services (Firebase, Koin, sync, ads):
        // the captures render fixed states and need none of them, and a local run would report to production.
        if ProcessInfo.processInfo.environment["XCTestConfigurationFilePath"] != nil {
            TestHostApp.main()
        } else {
            iOSApp.main()
        }
    }
}

/// An empty scene the screenshot tests open their own windows over.
struct TestHostApp: App {
    var body: some Scene {
        WindowGroup {
            Color.clear
        }
    }
}

struct iOSApp: App {
    let remoteConfigService: RemoteConfigDataSource
    let analyticsService: AnalyticsService
    let crashReporter: CrashReporter
    let downloadLiveActivity: BibleDownloadLiveActivity
    let reviewRequester: StoreKitReviewRequester
    let rewardedAdDataSource: IosRewardedAdDataSource
    let adsConsentDataSource: IosAdsConsentDataSource
    let nativeScreenFactory: SwiftUINativeScreenFactory

    init() {
        FirebaseApp.configure()
        remoteConfigService = IosRemoteConfigService(remoteConfig: RemoteConfig.remoteConfig())
        analyticsService = IosAnalyticsService()
        crashReporter = IosCrashReporter()
        reviewRequester = StoreKitReviewRequester()
        rewardedAdDataSource = IosRewardedAdDataSource()
        adsConsentDataSource = IosAdsConsentDataSource()
        nativeScreenFactory = SwiftUINativeScreenFactory()
        downloadLiveActivity = BibleDownloadLiveActivity()
        LegacyBibleDownloadSession.cancelLeftoverTasks()

        // Initialize Koin before any UI so a Bible download cut off by iOS ending the app resumes at launch.
        MainViewControllerKt.initializeKoinForIos(
            remoteConfigService: remoteConfigService,
            analyticsService: analyticsService,
            crashReporter: crashReporter,
            downloadLiveActivity: downloadLiveActivity,
            reviewRequester: reviewRequester,
            rewardedAdDataSource: rewardedAdDataSource,
            adsConsentDataSource: adsConsentDataSource,
            nativeScreenFactory: nativeScreenFactory
        )

        dlog("Koin initialized", tag: "INIT")

        // Allow notifications to appear while app is in foreground
        UNUserNotificationCenter.current().delegate = NotificationDelegate.shared
    }

    var body: some Scene {
        WindowGroup {
            ContentView(
                remoteConfigService: remoteConfigService,
                analyticsService: analyticsService,
                crashReporter: crashReporter,
                downloadLiveActivity: downloadLiveActivity,
                reviewRequester: reviewRequester,
                rewardedAdDataSource: rewardedAdDataSource,
                adsConsentDataSource: adsConsentDataSource,
                nativeScreenFactory: nativeScreenFactory
            )
            .onOpenURL { url in
                // The Google sign-in the login sheet starts comes back through the app's Google URL scheme.
                if GIDSignIn.sharedInstance.handle(url) { return }
                guard url.scheme == "bibleplanner" else { return }
                if url.host == "download" {
                    let parts = url.pathComponents.filter { $0 != "/" }
                    guard parts.count == 2 else { return }
                    MainViewControllerKt.handleDownloadAction(action: parts[0], versionId: parts[1])
                } else if url.host == "navigate" {
                    let path = url.pathComponents.filter { $0 != "/" }.first
                    if path == "bible-versions" {
                        NotificationTapRouter.shared.routeToBibleVersions(notificationId: nil)
                    }
                }
            }
        }
    }
}
