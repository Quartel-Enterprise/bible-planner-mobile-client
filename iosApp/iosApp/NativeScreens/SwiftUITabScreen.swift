import Shared
import SwiftUI

/// Hosts a SwiftUI tab body inside the tab bar; the root disposes it when the tab goes away for good.
final class SwiftUITabScreen: NativeScreen {
    let viewController: PlatformViewController
    private let onDispose: () -> Void

    init(rootView: some View, onDispose: @escaping () -> Void) {
        viewController = SwiftUITabScreen.makeController(rootView: rootView)
        self.onDispose = onDispose
    }

    private static func makeController(rootView: some View) -> PlatformViewController {
        #if os(iOS)
        if AppRootKind.current == .swiftUI {
            // The SwiftUI root hosts the tab inside its own TabView, where SwiftUI hands a UIKit navigation bar
            // neither the screen's title nor its toolbar, leaving an empty bar on top. A NavigationStack draws both,
            // with the large title the Compose root's navigation controller prefers.
            return UIHostingController(rootView: NavigationStack { rootView.largeNavigationTitle() })
        }
        #endif
        return makePageController(rootView: rootView, prefersLargeTitles: true)
    }

    func dispose() {
        onDispose()
    }
}
