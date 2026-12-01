import AppKit
import Observation
import SwiftUI

/// A height a sheet rests at, named like UIKit's detents so the shared screens pick the same ones on both platforms.
/// A Mac sheet doesn't resize by dragging, so it opens at the tallest one it's given.
struct SheetDetent {
    let height: CGFloat

    static func medium() -> SheetDetent {
        SheetDetent(height: 440)
    }

    static func large() -> SheetDetent {
        SheetDetent(height: 640)
    }
}

/// How a shared sheet or dialog route shows over the root.
enum NativePresentationStyle {
    /// A sheet of the window, as tall as the tallest of these.
    case sheet(detents: [SheetDetent])
    /// A clear layer over the window's content, for an alert or a progress card over the screens below.
    case dialog

    static var resizableSheet: NativePresentationStyle {
        .sheet(detents: [.medium(), .large()])
    }
}

/// Whether a presented screen is on screen, read from the SwiftUI environment by the alert of a dialog route, which
/// waits for its layer.
@Observable
final class NativePresentation {
    fileprivate(set) var isOnScreen = false
}

/// Presents a SwiftUI screen as a sheet of the window, or a dialog layer over it, for a route the shared UI draws as a
/// sheet. The root decides when it shows; Escape is the user closing it, which goes to the screen's ViewModel, or, for
/// a screen without a ViewModel to tell, pops its own route.
final class NativeSheetPresenter: NSObject {
    let viewController: NSViewController
    private let presentation: NativePresentation
    private let style: NativePresentationStyle
    /// The ViewModel's dismissal, or nil when the sheet pops its own route.
    private let onUserDismiss: (() -> Void)?
    private let canUserDismiss: () -> Bool
    private weak var host: NSViewController?
    private var popRoute: () -> Void = {}
    private var isWanted = false

    init(
        rootView: some View,
        style: NativePresentationStyle = .resizableSheet,
        canUserDismiss: @escaping () -> Bool = { true },
        onUserDismiss: (() -> Void)? = nil
    ) {
        let presentation = NativePresentation()
        let controller: SheetHostingController
        switch style {
        case let .sheet(detents):
            controller = SheetHostingController.sheet(
                rootView: rootView.environment(presentation),
                height: detents.map(\.height).max() ?? SheetDetent.large().height
            )
        case .dialog:
            controller = SheetHostingController(rootView: AnyView(rootView.environment(presentation)))
            controller.sizingOptions = []
        }
        viewController = controller
        self.presentation = presentation
        self.style = style
        self.canUserDismiss = canUserDismiss
        self.onUserDismiss = onUserDismiss
        super.init()
        controller.onCancel = { [weak self] in self?.userDidDismiss() }
    }

    func present(from host: NSViewController, popRoute: @escaping () -> Void) {
        self.host = host
        self.popRoute = popRoute
        isWanted = true
        presentWhenReady(attemptsLeft: Self.maxAttempts)
    }

    func dismiss() {
        isWanted = false
        presentation.isOnScreen = false
        guard let presenting = viewController.presentingViewController else { return }
        // What is stacked on it goes first, topmost down, as UIKit takes it along when the iOS sheet is dismissed.
        Self.dismissPresentations(on: viewController)
        presenting.dismiss(viewController)
    }

    private static func dismissPresentations(on controller: NSViewController) {
        for presented in (controller.presentedViewControllers ?? []).reversed() {
            dismissPresentations(on: presented)
            controller.dismiss(presented)
        }
    }

    /// The screen a new sheet or dialog stacks on: the window's topmost sheet, which a child controller may have
    /// presented (the listening player's presenter) where the host's own presentations don't reach, then whatever is
    /// presented on it.
    private static func topmostPresenter(from host: NSViewController) -> NSViewController {
        var presenter = host
        var window = host.view.window
        while let sheet = window?.attachedSheet {
            window = sheet
        }
        if window !== host.view.window, let sheetController = window?.contentViewController {
            presenter = sheetController
        }
        while let top = presenter.presentedViewControllers?.last {
            presenter = top
        }
        return presenter
    }

    /// Runs `action` once the sheets asked for are on screen. AppKit attaches a sheet at once, so that is the next turn
    /// of the run loop.
    static func afterArrivingSheets(_ action: @escaping () -> Void) {
        DispatchQueue.main.async(execute: action)
    }

    /// Tries while the root's view hasn't reached its window yet (the app still launching).
    private static let maxAttempts = 50

    private func presentWhenReady(attemptsLeft: Int) {
        guard isWanted, viewController.presentingViewController == nil, let host else { return }
        guard host.viewIfLoaded?.window != nil else {
            guard attemptsLeft > 0 else { return }
            DispatchQueue.main.asyncAfter(deadline: .now() + 0.1) { [weak self] in
                self?.presentWhenReady(attemptsLeft: attemptsLeft - 1)
            }
            return
        }
        // From the topmost screen presented, so a sheet stacks on the sheet or dialog it opens from.
        let presenter = Self.topmostPresenter(from: host)
        switch style {
        case .sheet:
            presenter.presentAsSheet(viewController)
        case .dialog:
            presenter.present(viewController, animator: OverlayPresentationAnimator())
        }
        // On the next turn, once AppKit has put it in its window, so a dialog's alert attaches to it.
        DispatchQueue.main.async { [weak self] in
            guard let self, self.isWanted else { return }
            self.presentation.isOnScreen = true
        }
    }

    private func userDidDismiss() {
        guard isWanted, canUserDismiss() else { return }
        // The root dismisses the sheet once its route pops.
        if let onUserDismiss {
            onUserDismiss()
        } else {
            popRoute()
        }
    }
}

/// Hands Escape to the presenter, which closes the sheet the way a swipe down does on iOS.
final class SheetHostingController: NSHostingController<AnyView> {
    var onCancel: (() -> Void)?

    private static var sheetWidth: CGFloat {
        520
    }

    /// A sheet of the window at a fixed size, whose toolbar items the window draws.
    static func sheet(rootView: some View, height: CGFloat) -> SheetHostingController {
        let controller = SheetHostingController(rootView: AnyView(rootView))
        controller.sizingOptions = []
        controller.preferredContentSize = CGSize(width: sheetWidth, height: height)
        // The window draws the screen's Done and Cancel buttons from its toolbar items.
        controller.sceneBridgingOptions = [.toolbars]
        return controller
    }

    override func cancelOperation(_ sender: Any?) {
        onCancel?()
    }
}

/// Shows a dialog route as a clear layer over the whole content of its presenter's window, fading in and out.
private final class OverlayPresentationAnimator: NSObject, NSViewControllerPresentationAnimator {
    func animatePresentation(of viewController: NSViewController, from fromViewController: NSViewController) {
        let container = fromViewController.view
        let view = viewController.view
        view.frame = container.bounds
        view.autoresizingMask = [.width, .height]
        view.alphaValue = 0
        container.addSubview(view)
        NSAnimationContext.runAnimationGroup { _ in
            view.animator().alphaValue = 1
        }
    }

    func animateDismissal(of viewController: NSViewController, from fromViewController: NSViewController) {
        let view = viewController.view
        NSAnimationContext.runAnimationGroup { _ in
            view.animator().alphaValue = 0
        } completionHandler: {
            view.removeFromSuperview()
        }
    }
}
