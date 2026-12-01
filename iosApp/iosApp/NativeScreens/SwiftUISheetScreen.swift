import Shared
import SwiftUI

/// A shared sheet route drawn in SwiftUI: Compose presents and dismisses it, and disposes it when the route is gone.
final class SwiftUISheetScreen: NativeSheetScreen {
    private let presenter: NativeSheetPresenter
    private let onDispose: () -> Void

    var viewController: PlatformViewController {
        presenter.viewController
    }

    init(presenter: NativeSheetPresenter, onDispose: @escaping () -> Void) {
        self.presenter = presenter
        self.onDispose = onDispose
    }

    /// `onUserDismiss` is the ViewModel's dismissal on a swipe down; without one the sheet pops its own route.
    convenience init(
        rootView: some View,
        style: NativePresentationStyle = .resizableSheet,
        canUserDismiss: @escaping () -> Bool = { true },
        onUserDismiss: (() -> Void)? = nil,
        onDispose: @escaping () -> Void
    ) {
        self.init(
            presenter: NativeSheetPresenter(
                rootView: rootView,
                style: style,
                canUserDismiss: canUserDismiss,
                onUserDismiss: onUserDismiss
            ),
            onDispose: onDispose
        )
    }

    func present(host: PlatformViewController, popRoute: @escaping () -> Void) {
        presenter.present(from: host, popRoute: popRoute)
    }

    func dismissSheet() {
        presenter.dismiss()
    }

    func dispose() {
        presenter.dismiss()
        onDispose()
    }
}
