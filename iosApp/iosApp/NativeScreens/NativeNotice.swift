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
        window.tintColor = UIColor(resource: .accent)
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

/// A message a closing screen leaves behind: the Compose root's snackbar, or a `NativeNotice` while a native sheet or
/// dialog other than the screen's own stays over the root, since the snackbar would sit under it.
enum NativeMessage {
    /// `screen` is the controller of the screen sending it, which is on its way out and doesn't count.
    static func show(_ text: String, isDismissible: Bool, buttonTitle: String, besides screen: UIViewController?) {
        if isNativeSheetOpen(besides: screen) {
            NativeNotice.show(title: text, buttonTitle: buttonTitle)
        } else {
            NativeSnackbar.shared.show(text: text, isDismissible: isDismissible)
        }
    }

    private static func isNativeSheetOpen(besides screen: UIViewController?) -> Bool {
        let appWindow = UIApplication.shared.connectedScenes
            .compactMap { $0 as? UIWindowScene }
            .flatMap(\.windows)
            .first { $0.windowLevel == .normal && !$0.isHidden }
        var presented = appWindow?.rootViewController?.presentedViewController
        while let controller = presented {
            if controller !== screen, !controller.isBeingDismissed {
                return true
            }
            presented = controller.presentedViewController
        }
        return false
    }
}
