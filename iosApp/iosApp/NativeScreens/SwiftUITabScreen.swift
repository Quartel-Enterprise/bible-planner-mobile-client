import Shared
import SwiftUI

/// Hosts a SwiftUI tab body inside the shared tab bar; Compose disposes it when the tab goes away for good.
final class SwiftUITabScreen: NativeScreen {
    let viewController: PlatformViewController
    private let onDispose: () -> Void

    init(rootView: some View, onDispose: @escaping () -> Void) {
        viewController = makePageController(rootView: rootView, prefersLargeTitles: true)
        self.onDispose = onDispose
    }

    func dispose() {
        onDispose()
    }
}
