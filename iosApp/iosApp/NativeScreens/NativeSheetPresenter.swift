import Shared
import SwiftUI
import UIKit

/// How a shared sheet or dialog route shows over the Compose root.
enum NativePresentationStyle {
    /// A page sheet resting at these heights, with a grabber.
    case sheet(detents: [UISheetPresentationController.Detent])
    /// A clear layer over the whole screen, for a system alert or a progress card over the screens below.
    case dialog

    static var resizableSheet: NativePresentationStyle {
        .sheet(detents: [.medium(), .large()])
    }
}

/// Presents a SwiftUI screen as a system sheet over the Compose root, for a route the shared UI draws as a sheet.
///
/// Compose decides when it shows (see `NativeSheetContent`); this only waits for UIKit to be ready. A swipe down is
/// the user closing the sheet, so it goes to the screen's ViewModel, which pops the route.
final class NativeSheetPresenter: NSObject, UIAdaptivePresentationControllerDelegate {
    /// How long to wait before trying again while another presentation is still moving.
    private static let retryDelay: TimeInterval = 0.1

    let viewController: UIViewController
    private let onUserDismiss: () -> Void
    private let canUserDismiss: () -> Bool
    private weak var host: UIViewController?
    private var isWanted = false

    init(
        rootView: some View,
        style: NativePresentationStyle = .resizableSheet,
        canUserDismiss: @escaping () -> Bool = { true },
        onUserDismiss: @escaping () -> Void
    ) {
        let hostingController = UIHostingController(rootView: rootView)
        switch style {
        case let .sheet(detents):
            hostingController.modalPresentationStyle = .pageSheet
            if let sheet = hostingController.sheetPresentationController {
                sheet.detents = detents
                sheet.prefersGrabberVisible = true
            }
        case .dialog:
            hostingController.modalPresentationStyle = .overFullScreen
            hostingController.modalTransitionStyle = .crossDissolve
            hostingController.view.backgroundColor = .clear
        }
        viewController = hostingController
        self.onUserDismiss = onUserDismiss
        self.canUserDismiss = canUserDismiss
        super.init()
        hostingController.presentationController?.delegate = self
    }

    func present(from host: UIViewController) {
        self.host = host
        isWanted = true
        presentWhenReady()
    }

    func dismiss() {
        isWanted = false
        dismissWhenReady()
    }

    /// A sheet whose work can't be left halfway (an account being deleted) refuses the swipe down.
    func presentationControllerShouldDismiss(_ presentationController: UIPresentationController) -> Bool {
        canUserDismiss()
    }

    func presentationControllerDidDismiss(_ presentationController: UIPresentationController) {
        // Compose already asked it to go (its route popped, or a Compose route above it): popping again would
        // remove another route.
        guard isWanted else { return }
        isWanted = false
        onUserDismiss()
    }

    private func presentWhenReady() {
        guard isWanted else { return }
        // Shown again while it still slides away from an earlier dismissal.
        if viewController.isBeingDismissed {
            retry { [weak self] in self?.presentWhenReady() }
            return
        }
        guard viewController.presentingViewController == nil else { return }
        // The window's root, since the Compose controller is a child that doesn't present on its own.
        guard var presenter = host?.view.window?.rootViewController ?? host else { return }
        while let presented = presenter.presentedViewController {
            // UIKit drops a presentation started while another one is still sliding away.
            if presented.isBeingDismissed || presented.isBeingPresented {
                retry { [weak self] in self?.presentWhenReady() }
                return
            }
            presenter = presented
        }
        guard presenter.view.window != nil else {
            retry { [weak self] in self?.presentWhenReady() }
            return
        }
        presenter.present(viewController, animated: true)
    }

    /// Retries hold the presenter strongly: Compose may drop the screen while the sheet still slides in, and a sheet
    /// nobody dismisses would stay on screen over a cleared ViewModel.
    private func dismissWhenReady() {
        guard !isWanted, let presenting = viewController.presentingViewController else { return }
        // An interactive swipe also reports isBeingDismissed, and the user may still cancel it.
        guard !viewController.isBeingPresented, !viewController.isBeingDismissed else {
            retry { self.dismissWhenReady() }
            return
        }
        // From the presenting controller, so a sheet stacked on this one goes away with it.
        presenting.dismiss(animated: true)
    }

    private func retry(_ action: @escaping () -> Void) {
        DispatchQueue.main.asyncAfter(deadline: .now() + Self.retryDelay, execute: action)
    }
}

/// A shared sheet route drawn in SwiftUI: Compose presents and dismisses it, and disposes it when the route is gone.
final class SwiftUISheetScreen: NativeSheetScreen {
    private let presenter: NativeSheetPresenter
    private let onDispose: () -> Void

    var viewController: UIViewController {
        presenter.viewController
    }

    init(
        rootView: some View,
        style: NativePresentationStyle = .resizableSheet,
        canUserDismiss: @escaping () -> Bool = { true },
        onUserDismiss: @escaping () -> Void,
        onDispose: @escaping () -> Void
    ) {
        presenter = NativeSheetPresenter(
            rootView: rootView,
            style: style,
            canUserDismiss: canUserDismiss,
            onUserDismiss: onUserDismiss
        )
        self.onDispose = onDispose
    }

    func present(host: UIViewController) {
        presenter.present(from: host)
    }

    func dismissSheet() {
        presenter.dismiss()
    }

    func dispose() {
        presenter.dismiss()
        onDispose()
    }
}
