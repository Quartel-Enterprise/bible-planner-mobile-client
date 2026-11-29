import Shared
import SwiftUI
import UIKit

/// Hosts a SwiftUI tab body inside the shared tab bar; Compose disposes it when the tab goes away for good.
final class SwiftUITabScreen: NativeScreen {
    let viewController: UIViewController
    private let onDispose: () -> Void

    init(rootView: some View, onDispose: @escaping () -> Void) {
        let hostingController = UIHostingController(rootView: rootView)
        // A SwiftUI NavigationStack inside the Compose interop view gets a zero leading layout margin,
        // which pins the large title to the screen edge; a UIKit navigation controller does not.
        let navigationController = UINavigationController(rootViewController: hostingController)
        navigationController.navigationBar.prefersLargeTitles = true
        viewController = navigationController
        self.onDispose = onDispose
    }

    func dispose() {
        onDispose()
    }
}
