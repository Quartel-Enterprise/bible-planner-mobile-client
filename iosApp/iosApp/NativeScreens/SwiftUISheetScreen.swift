import Observation
import Shared
import SwiftUI
#if os(iOS)
import UIKit
#endif

/// Where a sheet route's screen is drawn, read from the SwiftUI environment by a screen that draws its own chrome
/// beside the profile.
@Observable
final class SheetPlacement {
    /// Beside the Profile tab on a wide window, instead of presented as a sheet.
    fileprivate(set) var isInPane = false
}

/// A shared sheet route drawn in SwiftUI: Compose presents and dismisses it, and disposes it when the route is gone.
final class SwiftUISheetScreen: NativeSheetScreen {
    private let presenter: NativeSheetPresenter
    private let onDispose: () -> Void
    /// The ViewModel's dismissal, which a swipe down runs, kept for a screen closed while it shows beside the profile.
    private var userDismiss: (() -> Void)?
    /// Set for a screen a wide window shows beside the Profile tab instead of as a sheet.
    var profilePaneKind: ProfilePaneKind?
    private let placement: SheetPlacement
    #if os(macOS)
    /// The presenter's own Escape handler, put back when the screen leaves the pane.
    private var sheetCancel: (() -> Void)?
    #endif

    var viewController: PlatformViewController {
        presenter.viewController
    }

    init(presenter: NativeSheetPresenter, placement: SheetPlacement = SheetPlacement(), onDispose: @escaping () -> Void) {
        self.presenter = presenter
        self.placement = placement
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
        let placement = SheetPlacement()
        self.init(
            presenter: NativeSheetPresenter(
                rootView: rootView.environment(placement),
                style: style,
                canUserDismiss: canUserDismiss,
                onUserDismiss: onUserDismiss
            ),
            placement: placement,
            onDispose: onDispose
        )
        userDismiss = onUserDismiss
    }

    /// Tells the screen whether the root draws it beside the profile. On the Mac the pane leaves the window's toolbar
    /// to the profile, as a book beside the Books list does, so the screen draws its own title and Done there, and
    /// Escape, which the sheet's presenter only takes while it presents, closes the pane.
    func setShownInPane(_ isInPane: Bool, popRoute: @escaping () -> Void) {
        guard placement.isInPane != isInPane else { return }
        placement.isInPane = isInPane
        #if os(macOS)
        guard let controller = viewController as? SheetHostingController else { return }
        controller.sceneBridgingOptions = isInPane ? [] : [.toolbars]
        if isInPane {
            sheetCancel = controller.onCancel
            controller.onCancel = { [weak self] in self?.closeFromPane(popRoute: popRoute) }
        } else {
            controller.onCancel = sheetCancel
            sheetCancel = nil
        }
        #endif
    }

    /// Closes the screen while it shows beside the profile, where no sheet reports a swipe down: through its
    /// ViewModel, as its Done button does, or by popping its own route without one.
    func closeFromPane(popRoute: () -> Void) {
        if let userDismiss {
            userDismiss()
        } else {
            popRoute()
        }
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
