import Observation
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

/// Whether a presented screen has finished coming in, read from the SwiftUI environment by content that UIKit only
/// takes once its controller is on screen (an alert, which UIKit drops while its presenter is still being presented).
@Observable
final class NativePresentation {
    fileprivate(set) var isOnScreen = false
}

/// Presents a SwiftUI screen as a system sheet over the Compose root, for a route the shared UI draws as a sheet.
///
/// Compose decides when it shows (see `NativeSheetContent`); this only waits for UIKit to be ready. A swipe down is
/// the user closing the sheet, so it goes to the screen's ViewModel, which pops the route.
final class NativeSheetPresenter: NSObject, UIAdaptivePresentationControllerDelegate {
    /// How long to wait before trying again while another presentation is still moving.
    private static let retryDelay: TimeInterval = 0.1

    let viewController: UIViewController
    private let presentation: NativePresentation
    private let onUserDismiss: () -> Void
    private let canUserDismiss: () -> Bool
    /// How the hosted SwiftUI screen shows, or nil for a controller presented as it is (a system alert).
    private let style: NativePresentationStyle?
    private weak var host: UIViewController?
    private var isWanted = false
    /// Waiting for the sheet to finish sliding away, or to be gone already.
    private var dismissCallbacks: [() -> Void] = []

    convenience init(
        rootView: some View,
        style: NativePresentationStyle = .resizableSheet,
        canUserDismiss: @escaping () -> Bool = { true },
        onUserDismiss: @escaping () -> Void = {}
    ) {
        let presentation = NativePresentation()
        let hostingController = UIHostingController(rootView: rootView.environment(presentation))
        switch style {
        case .sheet:
            hostingController.modalPresentationStyle = .pageSheet
        case .dialog:
            hostingController.modalPresentationStyle = .overFullScreen
            hostingController.modalTransitionStyle = .crossDissolve
            hostingController.view.backgroundColor = .clear
        }
        self.init(
            viewController: hostingController,
            style: style,
            presentation: presentation,
            canUserDismiss: canUserDismiss,
            onUserDismiss: onUserDismiss
        )
    }

    /// Presents any controller as it is, such as a system alert for a route the shared UI draws as a dialog. It only
    /// closes through its own buttons, which reach the ViewModel, so nothing reports a swipe down.
    convenience init(viewController: UIViewController, onUserDismiss: @escaping () -> Void = {}) {
        self.init(
            viewController: viewController,
            style: nil,
            presentation: NativePresentation(),
            canUserDismiss: { true },
            onUserDismiss: onUserDismiss
        )
    }

    private init(
        viewController: UIViewController,
        style: NativePresentationStyle?,
        presentation: NativePresentation,
        canUserDismiss: @escaping () -> Bool,
        onUserDismiss: @escaping () -> Void
    ) {
        self.viewController = viewController
        self.style = style
        self.presentation = presentation
        self.onUserDismiss = onUserDismiss
        self.canUserDismiss = canUserDismiss
        super.init()
        configurePresentation()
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

    /// A sheet whose work can't be left halfway (an account being deleted) refuses the swipe down.
    func presentationControllerShouldDismiss(_ presentationController: UIPresentationController) -> Bool {
        canUserDismiss()
    }

    func presentationControllerDidDismiss(_ presentationController: UIPresentationController) {
        // Compose already asked it to go (its route popped, or a Compose route above it): popping again would
        // remove another route.
        presentation.isOnScreen = false
        finishDismissal()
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
        configurePresentation()
        presenter.present(viewController, animated: true) { [weak self] in
            self?.presentation.isOnScreen = true
        }
    }

    /// Set before every presentation: a sheet that stepped aside and comes back may get a new presentation
    /// controller, which would lose the detents and the delegate that reports a swipe down.
    private func configurePresentation() {
        guard let style else { return }
        if case let .sheet(detents) = style, let sheet = viewController.sheetPresentationController {
            sheet.detents = detents
            sheet.prefersGrabberVisible = true
        }
        viewController.presentationController?.delegate = self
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
        presentation.isOnScreen = false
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

    init(presenter: NativeSheetPresenter, onDispose: @escaping () -> Void) {
        self.presenter = presenter
        self.onDispose = onDispose
    }

    convenience init(
        rootView: some View,
        style: NativePresentationStyle = .resizableSheet,
        canUserDismiss: @escaping () -> Bool = { true },
        onUserDismiss: @escaping () -> Void = {},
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

    func present(host: UIViewController) {
        presenter.present(from: host)
    }

    func dismissSheet() {
        presenter.dismiss()
    }

    /// For Kotlin to keep the route's entry until the sheet has slid away. `@objc` because only `NativeLoginScreen`
    /// asks for it, and a subclass doesn't expose a method to an `@objc` protocol on its own.
    @objc func dismissSheet(onDismissed: @escaping () -> Void) {
        presenter.dismiss(onDismissed: onDismissed)
    }

    func dispose() {
        presenter.dismiss()
        onDispose()
    }
}
