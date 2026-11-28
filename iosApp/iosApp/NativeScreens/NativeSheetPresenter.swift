import Shared
import SwiftUI
import UIKit

/// Presents a SwiftUI screen as a system sheet over the Compose root, for a route the shared UI draws as a sheet.
///
/// Compose decides when it shows (see `NativeSheetContent`); this only waits for UIKit to be ready. A swipe down is
/// the user closing the sheet, so it goes to the screen's ViewModel, which pops the route.
final class NativeSheetPresenter: NSObject, UIAdaptivePresentationControllerDelegate {
    /// How long to wait before trying again while another presentation is still moving.
    private static let retryDelay: TimeInterval = 0.1

    let viewController: UIViewController
    private let onUserDismiss: () -> Void
    private weak var host: UIViewController?
    private var isWanted = false
    /// Waiting for the sheet to finish sliding away, or to be gone already.
    private var dismissCallbacks: [() -> Void] = []

    convenience init(
        rootView: some View,
        detents: [UISheetPresentationController.Detent] = [.medium(), .large()],
        onUserDismiss: @escaping () -> Void
    ) {
        let hostingController = UIHostingController(rootView: rootView)
        hostingController.modalPresentationStyle = .pageSheet
        if let sheet = hostingController.sheetPresentationController {
            sheet.detents = detents
            sheet.prefersGrabberVisible = true
        }
        self.init(viewController: hostingController, onUserDismiss: onUserDismiss)
        hostingController.presentationController?.delegate = self
    }

    /// Presents any controller the same way, such as an alert, which UIKit dismisses itself when a button is tapped.
    init(viewController: UIViewController, onUserDismiss: @escaping () -> Void) {
        self.viewController = viewController
        self.onUserDismiss = onUserDismiss
        super.init()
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

    /// Dismisses it and calls `onDismissed` once it is off screen, at once when it isn't shown.
    func dismiss(onDismissed: @escaping () -> Void) {
        dismissCallbacks.append(onDismissed)
        dismiss()
    }

    func presentationControllerDidDismiss(_ presentationController: UIPresentationController) {
        finishDismissal()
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
        // Shown again before it went away, or already gone: nothing is left to wait for.
        guard !isWanted, let presenting = viewController.presentingViewController else {
            finishDismissal()
            return
        }
        // An interactive swipe also reports isBeingDismissed, and the user may still cancel it.
        guard !viewController.isBeingPresented, !viewController.isBeingDismissed else {
            retry { self.dismissWhenReady() }
            return
        }
        // From the presenting controller, so a sheet stacked on this one goes away with it.
        presenting.dismiss(animated: true) { self.finishDismissal() }
    }

    private func finishDismissal() {
        let callbacks = dismissCallbacks
        dismissCallbacks = []
        callbacks.forEach { $0() }
    }

    private func retry(_ action: @escaping () -> Void) {
        DispatchQueue.main.asyncAfter(deadline: .now() + Self.retryDelay, execute: action)
    }
}

/// A shared sheet route drawn in SwiftUI: Compose presents and dismisses it, and disposes it when the route is gone.
/// Open for a sheet that Kotlin also talks to, such as the login's.
class SwiftUISheetScreen: NativeSheetScreen {
    private let presenter: NativeSheetPresenter
    private let onDispose: () -> Void

    var viewController: UIViewController {
        presenter.viewController
    }

    init(
        rootView: some View,
        detents: [UISheetPresentationController.Detent] = [.medium(), .large()],
        onUserDismiss: @escaping () -> Void,
        onDispose: @escaping () -> Void
    ) {
        presenter = NativeSheetPresenter(rootView: rootView, detents: detents, onUserDismiss: onUserDismiss)
        self.onDispose = onDispose
    }

    func present(host: UIViewController) {
        presenter.present(from: host)
    }

    func dismissSheet() {
        presenter.dismiss()
    }

    /// For Kotlin to keep the route's entry until the sheet has slid away.
    func dismissSheet(onDismissed: @escaping () -> Void) {
        presenter.dismiss(onDismissed: onDismissed)
    }

    func dispose() {
        presenter.dismiss()
        onDispose()
    }
}
