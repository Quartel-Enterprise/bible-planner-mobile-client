import Shared
import SwiftUI

/// Hosts a SwiftUI tab body inside the tab bar; the root disposes it when the tab goes away for good.
final class SwiftUITabScreen: NativeScreen {
    let viewController: PlatformViewController
    private let onDispose: () -> Void

    init(rootView: some View, onDispose: @escaping () -> Void) {
        #if os(iOS)
        switch AppRootKind.current {
        case .swiftUI:
            // The SwiftUI root hosts the tab inside its own TabView, where SwiftUI hands a UIKit navigation bar
            // neither the screen's title nor its toolbar, leaving an empty bar on top. A NavigationStack draws both.
            viewController = UIHostingController(rootView: NavigationStack { rootView })
        case .compose:
            viewController = makePageController(rootView: rootView, prefersLargeTitles: true)
        }
        #else
        viewController = makePageController(rootView: rootView, prefersLargeTitles: true)
        #endif
        self.onDispose = onDispose
    }

    func dispose() {
        onDispose()
    }
}
