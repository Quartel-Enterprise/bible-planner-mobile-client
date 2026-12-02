import Shared
import SwiftUI

/// The native Mac app: the iOS app's SwiftUI screens and root, over the Shared framework built for macOS. Firebase,
/// AdMob, notifications and the Apple and Google sign-in have no Mac version yet: Kotlin binds its desktop fallbacks
/// for them (`initializeKoinForMacos`), and the screens hide what can't work here.
@main
struct MacApp: App {
    private let nativeScreenFactory: SwiftUINativeScreenFactory
    private let reviewRequester: StoreKitReviewRequester
    /// The menu's language, which the window follows for it as the screens follow theirs.
    @State private var localization = NativeLocalization.current()

    init() {
        // Before any window, so the screens find their ViewModels.
        reviewRequester = StoreKitReviewRequester()
        MacosKoinKt.initializeKoinForMacos(reviewRequester: reviewRequester)
        nativeScreenFactory = SwiftUINativeScreenFactory()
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
