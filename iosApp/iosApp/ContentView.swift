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
    let nativeScreenFactory: SwiftUINativeScreenFactory

    var body: some View {
        root.background(WindowAccentTint())
    }

    @ViewBuilder
    private var root: some View {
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
            nativeScreenFactory: nativeScreenFactory
        )
        .ignoresSafeArea()
    }
}

/// Gives the app's window the accent color as its tint. Every screen is a hosting controller UIKit presents in that
/// window, and takes its tint, so SwiftUI's own `tint` on the root wouldn't reach them; the window's default tint is
/// the system's blue, whatever the target's global accent color names.
private struct WindowAccentTint: UIViewRepresentable {
    func makeUIView(context: Context) -> UIView {
        WindowTintView()
    }

    func updateUIView(_ uiView: UIView, context: Context) {}

    private final class WindowTintView: UIView {
        override func didMoveToWindow() {
            super.didMoveToWindow()
            window?.tintColor = UIColor(resource: .accent)
        }
    }
}

/// Which root draws the app: the SwiftUI root (`NativeRootView`) by default. Launching with the `-useComposeRoot YES`
/// argument opens the Compose root (`MainViewController`) instead, kept for one release to compare the two.
enum AppRootKind {
    case compose
    case swiftUI

    /// Read once per launch, so every screen built later agrees with the root the app opened with.
    static let current: AppRootKind = UserDefaults.standard.bool(forKey: "useComposeRoot") ? .compose : .swiftUI
}
