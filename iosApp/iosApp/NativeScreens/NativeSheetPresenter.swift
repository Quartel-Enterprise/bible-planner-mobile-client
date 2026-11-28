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
    private let isSheet: Bool
    private weak var host: UIViewController?
    private var isWanted = false

    /// Presents any controller as it is, such as an alert for a route the shared UI draws as a dialog.
    convenience init(viewController: UIViewController, onUserDismiss: @escaping () -> Void) {
        self.init(viewController: viewController, isSheet: false, onUserDismiss: onUserDismiss)
    }

    convenience init(rootView: some View, onUserDismiss: @escaping () -> Void) {
        let hostingController = UIHostingController(rootView: rootView)
        hostingController.modalPresentationStyle = .pageSheet
        self.init(viewController: hostingController, isSheet: true, onUserDismiss: onUserDismiss)
    }

    private init(viewController: UIViewController, isSheet: Bool, onUserDismiss: @escaping () -> Void) {
        self.viewController = viewController
        self.isSheet = isSheet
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

    func presentationControllerDidDismiss(_ presentationController: UIPresentationController) {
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
        configureSheet()
        presenter.present(viewController, animated: true)
    }

    /// Set before every presentation: a sheet that stepped aside and comes back may get a new presentation
    /// controller, which would lose the detents and the delegate that reports a swipe down.
    private func configureSheet() {
        guard isSheet else { return }
        if let sheet = viewController.sheetPresentationController {
            sheet.detents = [.medium(), .large()]
            sheet.prefersGrabberVisible = true
        }
        viewController.presentationController?.delegate = self
    }

    private func dismissWhenReady() {
        guard !isWanted, let presenting = viewController.presentingViewController else { return }
        guard !viewController.isBeingPresented else {
            // Held strongly: a route popped while its sheet still slides in is disposed right away, and a weak
            // reference would drop this dismissal and leave the sheet on screen with nothing behind it.
            retry { self.dismissWhenReady() }
            return
        }
        guard !viewController.isBeingDismissed else { return }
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

    init(presenter: NativeSheetPresenter, onDispose: @escaping () -> Void) {
        self.presenter = presenter
        self.onDispose = onDispose
    }

    convenience init(rootView: some View, onUserDismiss: @escaping () -> Void, onDispose: @escaping () -> Void) {
        self.init(
            presenter: NativeSheetPresenter(rootView: rootView, onUserDismiss: onUserDismiss),
            onDispose: onDispose
        )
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
