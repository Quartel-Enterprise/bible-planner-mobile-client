import Shared
import SwiftUI

/// Hosts a SwiftUI tab body inside the tab bar; the root disposes it when the tab goes away for good.
final class SwiftUITabScreen: NativeScreen {
    let viewController: PlatformViewController
    private let onDispose: () -> Void

    /// `usesLargeTitle` is false for a tab that names itself in the tab bar alone and puts a control or the search
    /// field where its title would be.
    init(rootView: some View, usesLargeTitle: Bool = true, onDispose: @escaping () -> Void) {
        viewController = SwiftUITabScreen.makeController(rootView: rootView, usesLargeTitle: usesLargeTitle)
        self.onDispose = onDispose
    }

    private static func makeController(rootView: some View, usesLargeTitle: Bool) -> PlatformViewController {
        #if os(iOS)
        if AppRootKind.current == .swiftUI {
            // The SwiftUI root hosts the tab inside its own TabView, where SwiftUI hands a UIKit navigation bar
            // neither the screen's title nor its toolbar, leaving an empty bar on top. A NavigationStack draws both,
            // with the large title the Compose root's navigation controller prefers.
            return UIHostingController(rootView: NavigationStack { rootView.navigationTitleSize(isLarge: usesLargeTitle) })
        }
        #endif
        return makePageController(rootView: rootView, prefersLargeTitles: usesLargeTitle)
    }

    func dispose() {
        onDispose()
    }
}
