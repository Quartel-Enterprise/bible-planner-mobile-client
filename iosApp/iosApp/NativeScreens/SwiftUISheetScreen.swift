import Shared
import SwiftUI
#if os(iOS)
import UIKit
#endif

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

/// One button of a dialog route's alert.
struct NativeAlertButton {
    let title: String
    var role: ButtonRole? = nil
    /// Whether Return picks it, as UIKit's preferred action.
    var isPreferred = false
    let action: () -> Void
}

extension SwiftUISheetScreen {
    /// A dialog route the shared UI draws as a dialog, as a system alert described once for both platforms. An alert
    /// can't be swiped away: it only closes through its buttons, which reach the ViewModel.
    static func alert(
        title: String,
        message: String? = nil,
        buttons: [NativeAlertButton],
        onDispose: @escaping () -> Void
    ) -> SwiftUISheetScreen {
        #if os(iOS)
        let content = NativeAlertContent(
            title: title,
            message: message,
            actions: buttons.map { button in
                NativeAlertAction(
                    title: button.title,
                    style: button.role == .cancel ? .cancel : button.role == .destructive ? .destructive : .default,
                    isPreferred: button.isPreferred,
                    handler: button.action
                )
            }
        )
        return SwiftUISheetScreen(
            presenter: NativeSheetPresenter(viewController: content.makeController()),
            onDispose: onDispose
        )
        #else
        return SwiftUISheetScreen(
            rootView: NativeAlertView(title: title, message: message, buttons: buttons),
            style: .dialog,
            onDispose: onDispose
        )
        #endif
    }
}
