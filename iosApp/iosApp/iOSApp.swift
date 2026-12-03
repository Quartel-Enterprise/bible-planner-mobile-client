import SwiftUI
import FirebaseAnalytics
import FirebaseCore
import FirebaseRemoteConfig
import GoogleSignIn
import UserNotifications
import Shared

@main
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
        #if DEBUG
        // An App Store capture's launch sends nothing to Firebase Analytics (docs/store-listing-screenshots.md).
        if StoreScreenshotsRun.current != nil {
            Analytics.setAnalyticsCollectionEnabled(false)
        }
        #endif
        remoteConfigService = IosRemoteConfigService(remoteConfig: RemoteConfig.remoteConfig())
        analyticsService = IosAnalyticsService()
        crashReporter = IosCrashReporter()
        reviewRequester = StoreKitReviewRequester()
        rewardedAdDataSource = IosRewardedAdDataSource()
        adsConsentDataSource = IosAdsConsentDataSource()
        nativeScreenFactory = SwiftUINativeScreenFactory()
        downloadLiveActivity = BibleDownloadLiveActivity()
        LegacyBibleDownloadSession.cancelLeftoverTasks()

        #if DEBUG
        // An App Store capture's launch runs on a database of its own, seeded below (docs/store-listing-screenshots.md).
        let storeScreenshotsRun = StoreScreenshotsRun.current
        if let run = storeScreenshotsRun {
            StoreScreenshots.shared.prepare(languageTag: run.languageTag, isDark: run.isDark, screenCode: run.screenCode)
        }
        #endif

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

        #if DEBUG
        if storeScreenshotsRun != nil {
            StoreScreenshots.shared.seedAndOpen()
        }
        #endif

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
            .hidingStatusBarForStoreScreenshots()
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

private extension View {
    /// The App Store frames draw their own status bar over the capture, so a capture's launch hides the app's.
    @ViewBuilder
    func hidingStatusBarForStoreScreenshots() -> some View {
        #if DEBUG
        if StoreScreenshotsRun.current != nil {
            // Hiding it takes the iPad's 24 points of status bar out of the safe area, which the frame's status bar
            // needs, so the iPad gets them back; an iPhone keeps its sensor housing's inset either way.
            statusBarHidden(true)
                .safeAreaPadding(.top, UIDevice.current.userInterfaceIdiom == .pad ? 24 : 0)
        } else {
            self
        }
        #else
        self
        #endif
    }
}
