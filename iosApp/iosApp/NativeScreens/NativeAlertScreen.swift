import Shared
import UIKit

/// One button of a native alert.
struct NativeAlertAction {
    let title: String
    var style: UIAlertAction.Style = .default
    var isPreferred = false
    let handler: () -> Void
}

/// What a native alert shows.
struct NativeAlertContent {
    let title: String
    var message: String? = nil
    let actions: [NativeAlertAction]

    func makeController() -> UIAlertController {
        let alert = UIAlertController(title: title, message: message, preferredStyle: .alert)
        for action in actions {
            let alertAction = UIAlertAction(title: action.title, style: action.style) { _ in action.handler() }
            alert.addAction(alertAction)
            if action.isPreferred {
                alert.preferredAction = alertAction
            }
        }
        return alert
    }
}

/// A shared dialog route drawn as a system alert: Compose presents and dismisses it like a native sheet.
///
/// UIKit closes an alert as soon as one of its buttons is tapped, before the ViewModel pops the route, so a route that
/// stays on with new content (the notification permission's settings step) gets a new alert through `show(_:)`.
final class NativeAlertScreen: NativeSheetScreen {
    private var presenter: NativeSheetPresenter
    private weak var host: UIViewController?
    private var popRoute: () -> Void = {}
    private var isShown = false
    private let onDispose: () -> Void

    var viewController: UIViewController {
        presenter.viewController
    }

    init(content: NativeAlertContent, onDispose: @escaping () -> Void) {
        presenter = Self.makePresenter(content)
        self.onDispose = onDispose
    }

    /// Replaces the alert: the one on screen goes away and the new one shows while Compose shows the route.
    func show(_ content: NativeAlertContent) {
        presenter.dismiss()
        presenter = Self.makePresenter(content)
        if isShown, let host {
            presenter.present(from: host, popRoute: popRoute)
        }
    }

    func present(host: UIViewController, popRoute: @escaping () -> Void) {
        self.host = host
        self.popRoute = popRoute
        isShown = true
        presenter.present(from: host, popRoute: popRoute)
    }

    func dismissSheet() {
        isShown = false
        presenter.dismiss()
    }

    func dispose() {
        dismissSheet()
        onDispose()
    }

    /// An alert has no swipe to dismiss: each of its buttons sends its own event instead.
    private static func makePresenter(_ content: NativeAlertContent) -> NativeSheetPresenter {
        NativeSheetPresenter(viewController: content.makeController())
    }
}

/// A message that outlives the screen sending it, such as the login result once its sheet closes: a system alert over
/// everything, native sheets included, which would cover the Compose root's snackbar.
///
/// It shows from a window of its own, so a sheet still closing (the login dismisses from its presenting controller,
/// which takes whatever is stacked on it) can't take the alert with it.
enum NativeNotice {
    /// Kept until its button is tapped, since the screen that showed it is usually gone by then.
    private static var window: UIWindow?

    static func show(title: String, buttonTitle: String) {
        guard let scene = UIApplication.shared.connectedScenes
            .first(where: { $0.activationState == .foregroundActive }) as? UIWindowScene
        else { return }
        let appWindow = scene.windows.first { $0.windowLevel == .normal }
        Self.window?.isHidden = true
        let window = UIWindow(windowScene: scene)
        window.windowLevel = .alert
        window.rootViewController = UIViewController()
        let content = NativeAlertContent(
            title: title,
            actions: [
                NativeAlertAction(title: buttonTitle, handler: { [weak window] in
                    window?.isHidden = true
                    // A newer notice may have replaced this one.
                    guard Self.window === window else { return }
                    Self.window = nil
                    appWindow?.makeKey()
                }),
            ]
        )
        Self.window = window
        window.makeKeyAndVisible()
        window.rootViewController?.present(content.makeController(), animated: true)
    }
}
