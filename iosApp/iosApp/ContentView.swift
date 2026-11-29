import UIKit
import SwiftUI
import Shared

struct ComposeView: UIViewControllerRepresentable {
    let remoteConfigService: RemoteConfigDataSource
    let analyticsService: AnalyticsService
    let crashReporter: CrashReporter
    let downloadLiveActivity: BibleDownloadLiveActivity
    let reviewRequester: StoreKitReviewRequester
    let rewardedAdDataSource: IosRewardedAdDataSource
    let adsConsentDataSource: IosAdsConsentDataSource
    let releaseNotesScreenFactory: SwiftUIReleaseNotesScreenFactory
    let nativeScreenFactory: SwiftUINativeScreenFactory

    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController(
            remoteConfigService: remoteConfigService,
            analyticsService: analyticsService,
            crashReporter: crashReporter,
            downloadLiveActivity: downloadLiveActivity,
            reviewRequester: reviewRequester,
            rewardedAdDataSource: rewardedAdDataSource,
            adsConsentDataSource: adsConsentDataSource,
            releaseNotesScreenFactory: releaseNotesScreenFactory,
            nativeScreenFactory: nativeScreenFactory
        )
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

struct ContentView: View {
    let remoteConfigService: RemoteConfigDataSource
    let analyticsService: AnalyticsService
    let crashReporter: CrashReporter
    let downloadLiveActivity: BibleDownloadLiveActivity
    let reviewRequester: StoreKitReviewRequester
    let rewardedAdDataSource: IosRewardedAdDataSource
    let adsConsentDataSource: IosAdsConsentDataSource
    let releaseNotesScreenFactory: SwiftUIReleaseNotesScreenFactory
    let nativeScreenFactory: SwiftUINativeScreenFactory

    var body: some View {
        switch AppRootKind.current {
        case .compose:
            composeRoot
        case .swiftUI:
            NativeRootView(nativeScreenFactory: nativeScreenFactory)
                .ignoresSafeArea()
        }
    }

    private var composeRoot: some View {
        ComposeView(
            remoteConfigService: remoteConfigService,
            analyticsService: analyticsService,
            crashReporter: crashReporter,
            downloadLiveActivity: downloadLiveActivity,
            reviewRequester: reviewRequester,
            rewardedAdDataSource: rewardedAdDataSource,
            adsConsentDataSource: adsConsentDataSource,
            releaseNotesScreenFactory: releaseNotesScreenFactory,
            nativeScreenFactory: nativeScreenFactory
        )
        .ignoresSafeArea()
    }
}

/// Which root draws the app. The SwiftUI root (`NativeRootView`) draws the shared back stack, the tab bar and the wide
/// panes, but the root overlays (snackbar, day completion banner, Bible updates prompt, background study card, in-app
/// update progress), the login sheet and the release notes still need the Compose root, so Compose stays the default.
/// Launching with the `-useSwiftUIRoot YES` argument opens the SwiftUI root instead.
enum AppRootKind {
    case compose
    case swiftUI

    static var current: AppRootKind {
        UserDefaults.standard.bool(forKey: "useSwiftUIRoot") ? .swiftUI : .compose
    }
}
