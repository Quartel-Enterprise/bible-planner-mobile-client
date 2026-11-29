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
/// Compose decides when it shows (see `NativeSheetContent`); this only waits for UIKit to be ready, by following the
/// transition in flight or the host's view reaching a window rather than a timer. A swipe down is the user closing the
/// sheet: it goes to the screen's ViewModel, which pops the route, or, for a screen without a ViewModel to tell, the
/// sheet pops its own route.
final class NativeSheetPresenter: NSObject, UIAdaptivePresentationControllerDelegate {
    let viewController: UIViewController
    private let presentation: NativePresentation
    /// The ViewModel's dismissal, or nil when the sheet pops its own route on a swipe down.
    private let onUserDismiss: (() -> Void)?
    private let canUserDismiss: () -> Bool
    /// How the hosted SwiftUI screen shows, or nil for a controller presented as it is (a system alert).
    private let style: NativePresentationStyle?
    private weak var host: UIViewController?
    /// Pops this sheet's route, from the host that presents it.
    private var popRoute: () -> Void = {}
    private var isWanted = false
    /// Waiting for the sheet to finish sliding away, or to be gone already.
    private var dismissCallbacks: [() -> Void] = []
    /// Waits for a view to reach or leave a window, while the host or the controller on top is off screen (the app in
    /// the background, or a back stack restored before its window).
    private var windowObserver: WindowChangeObserver?
    /// Turns of the run loop spent waiting for a transition UIKit gave no coordinator for, capped before it waits for a
    /// window change instead.
    private var retriesWithoutCoordinator = 0
    /// Waits for the app to come back, which a controller dismissed while off screen reports through no view.
    private var activationObserver: NSObjectProtocol?

    convenience init(
        rootView: some View,
        style: NativePresentationStyle = .resizableSheet,
        canUserDismiss: @escaping () -> Bool = { true },
        onUserDismiss: (() -> Void)? = nil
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
    convenience init(viewController: UIViewController) {
        self.init(
            viewController: viewController,
            style: nil,
            presentation: NativePresentation(),
            canUserDismiss: { true },
            onUserDismiss: nil
        )
    }

    private init(
        viewController: UIViewController,
        style: NativePresentationStyle?,
        presentation: NativePresentation,
        canUserDismiss: @escaping () -> Bool,
        onUserDismiss: (() -> Void)?
    ) {
        self.viewController = viewController
        self.style = style
        self.presentation = presentation
        self.onUserDismiss = onUserDismiss
        self.canUserDismiss = canUserDismiss
        super.init()
        configurePresentation()
    }

    func present(from host: UIViewController, popRoute: @escaping () -> Void) {
        self.host = host
        self.popRoute = popRoute
        isWanted = true
        if !presentation.isOnScreen {
            Self.arriving.insert(ObjectIdentifier(self))
        }
        presentWhenReady()
    }

    func dismiss() {
        isWanted = false
        markArrived()
        stopWaitingForWindow()
        dismissWhenReady()
    }

    /// Sheets asked to show that UIKit hasn't put on screen yet, and what waits for them.
    private static var arriving: Set<ObjectIdentifier> = []
    private static var afterArrival: [() -> Void] = []

    /// Runs `action` once every sheet Compose asked for is on screen (or no longer wanted), at once when none is
    /// arriving: a message for the user then shows over the sheet coming back instead of under it.
    static func afterArrivingSheets(_ action: @escaping () -> Void) {
        if arriving.isEmpty {
            action()
        } else {
            afterArrival.append(action)
        }
    }

    deinit {
        Self.markArrived(ObjectIdentifier(self))
    }

    private func markArrived() {
        Self.markArrived(ObjectIdentifier(self))
    }

    private static func markArrived(_ presenter: ObjectIdentifier) {
        guard arriving.remove(presenter) != nil, arriving.isEmpty else { return }
        let actions = afterArrival
        afterArrival = []
        actions.forEach { $0() }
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
        if let onUserDismiss {
            onUserDismiss()
        } else {
            popRoute()
        }
    }

    private func presentWhenReady() {
        guard isWanted else { return }
        // Shown again while it still slides away from an earlier dismissal.
        if viewController.isBeingDismissed {
            afterTransition(of: viewController) { [weak self] in self?.presentWhenReady() }
            return
        }
        guard viewController.presentingViewController == nil, let host else { return }
        guard host.view.window != nil else {
            waitForWindow(of: host.view)
            return
        }
        // The window's root, since the Compose controller is a child that doesn't present on its own.
        guard var presenter = host.view.window?.rootViewController else { return }
        while let presented = presenter.presentedViewController {
            // UIKit drops a presentation started while another one is still sliding away.
            if presented.isBeingDismissed || presented.isBeingPresented {
                afterTransition(of: presented) { [weak self] in self?.presentWhenReady() }
                return
            }
            presenter = presented
        }
        guard presenter.view.window != nil else {
            // From the root again on any change: that controller may be dismissed instead of reaching a window.
            waitForWindow(of: presenter.view)
            return
        }
        configurePresentation()
        retriesWithoutCoordinator = 0
        presenter.present(viewController, animated: true) { [weak self] in
            self?.presentation.isOnScreen = true
            self?.markArrived()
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

    /// The waits hold the presenter strongly: Compose may drop the screen while the sheet still slides in, and a sheet
    /// nobody dismisses would stay on screen over a cleared ViewModel.
    private func dismissWhenReady() {
        // Shown again before it went away, or already gone: nothing is left to wait for.
        guard !isWanted, let presenting = viewController.presentingViewController else {
            finishDismissal()
            return
        }
        // An interactive swipe also reports isBeingDismissed, and the user may still cancel it.
        guard !viewController.isBeingPresented, !viewController.isBeingDismissed else {
            afterTransition(of: viewController) { self.dismissWhenReady() }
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

    /// Runs `action` once the transition moving `controller` ends, a swipe the user cancels included. Without a
    /// transition coordinator (a transition that hasn't started yet) it tries again on the next few turns of the run
    /// loop, then waits for the controller's view to reach or leave its window, which ends every presentation and
    /// dismissal, instead of trying again on every turn.
    private func afterTransition(of controller: UIViewController, _ action: @escaping () -> Void) {
        let isQueued = controller.transitionCoordinator?.animate(alongsideTransition: nil) { _ in
            // UIKit settles the controllers right after the transition's completion.
            DispatchQueue.main.async(execute: action)
        } ?? false
        if isQueued {
            retriesWithoutCoordinator = 0
            return
        }
        guard let view = controller.viewIfLoaded, retriesWithoutCoordinator >= Self.maxRetriesWithoutCoordinator else {
            retriesWithoutCoordinator += 1
            DispatchQueue.main.async(execute: action)
            return
        }
        retriesWithoutCoordinator = 0
        let observer = WindowChangeObserver { observer in
            observer.removeFromSuperview()
            action()
        }
        view.addSubview(observer)
    }

    private static let maxRetriesWithoutCoordinator = 3

    private func waitForWindow(of view: UIView) {
        stopWaitingForWindow()
        let observer = WindowChangeObserver { [weak self] _ in
            self?.stopWaitingForWindow()
            self?.presentWhenReady()
        }
        view.addSubview(observer)
        windowObserver = observer
        activationObserver = NotificationCenter.default.addObserver(
            forName: UIApplication.didBecomeActiveNotification,
            object: nil,
            queue: .main
        ) { [weak self] _ in
            self?.stopWaitingForWindow()
            self?.presentWhenReady()
        }
    }

    private func stopWaitingForWindow() {
        windowObserver?.removeFromSuperview()
        windowObserver = nil
        if let activationObserver {
            NotificationCenter.default.removeObserver(activationObserver)
        }
        activationObserver = nil
    }
}

/// An empty view that reports once when its superview reaches or leaves a window, so a sheet waits for UIKit without
/// polling. Being added or removed is not a change: it compares with the window its superview had when it was added.
private final class WindowChangeObserver: UIView {
    private let onChange: (WindowChangeObserver) -> Void
    private weak var windowWhenAdded: UIWindow?
    private var hasReported = false

    init(onChange: @escaping (WindowChangeObserver) -> Void) {
        self.onChange = onChange
        super.init(frame: .zero)
        isHidden = true
        isUserInteractionEnabled = false
    }

    @available(*, unavailable)
    required init?(coder: NSCoder) {
        fatalError("init(coder:) is not supported")
    }

    override func willMove(toSuperview newSuperview: UIView?) {
        super.willMove(toSuperview: newSuperview)
        if let newSuperview {
            windowWhenAdded = newSuperview.window
        } else {
            // Removed by its owner, which stopped waiting: nothing is left to report.
            hasReported = true
        }
    }

    override func didMoveToWindow() {
        super.didMoveToWindow()
        guard !hasReported, superview != nil, window !== windowWhenAdded else { return }
        hasReported = true
        // On the next turn, once the window has laid the view out and UIKit has settled the controllers.
        DispatchQueue.main.async { [self] in onChange(self) }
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

    func present(host: UIViewController, popRoute: @escaping () -> Void) {
        presenter.present(from: host, popRoute: popRoute)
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
