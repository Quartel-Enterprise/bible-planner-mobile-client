import AppKit
import Shared
import SwiftUI

/// A message that outlives the screen sending it, such as a result once its sheet closes: an alert attached to the
/// topmost sheet or the window, over native sheets, which would cover the root's snackbar.
enum NativeNotice {
    /// `screen` is the controller of the screen sending it, which is on its way out and doesn't count.
    static func show(title: String, buttonTitle: String, besides screen: NSViewController? = nil) {
        let alert = NSAlert()
        alert.messageText = title
        alert.addButton(withTitle: buttonTitle)
        // On the next turn, once the sheet sending it has ended, so the alert doesn't attach to a sheet on its way
        // out. As a sheet it leaves the caller running, where a modal alert would hold it until the user answers.
        DispatchQueue.main.async {
            guard let window = NativeNotice.topmostWindow(besides: screen) else { return }
            alert.beginSheetModal(for: window)
        }
    }

    /// The app's window, or the topmost sheet on it other than `screen`'s.
    static func topmostWindow(besides screen: NSViewController?) -> NSWindow? {
        var topmost = appWindow
        var sheet = topmost?.attachedSheet
        while let window = sheet {
            if window.contentViewController !== screen {
                topmost = window
            }
            sheet = window.attachedSheet
        }
        return topmost
    }

    static var appWindow: NSWindow? {
        NSApplication.shared.mainWindow ?? NSApplication.shared.windows.first { $0.isVisible }
    }
}

/// A message a closing screen leaves behind: the root's snackbar, or a `NativeNotice` while a sheet other than the
/// screen's own stays over the window, since the snackbar would sit under it.
enum NativeMessage {
    /// `screen` is the controller of the screen sending it, which is on its way out and doesn't count.
    static func show(_ text: String, isDismissible: Bool, buttonTitle: String, besides screen: NSViewController?) {
        if NativeNotice.topmostWindow(besides: screen) !== NativeNotice.appWindow {
            NativeNotice.show(title: text, buttonTitle: buttonTitle, besides: screen)
        } else {
            NativeSnackbar.shared.show(text: text, isDismissible: isDismissible)
        }
    }
}

/// A dialog route's alert, which iOS builds with `UIAlertController`: a clear layer over the window, with the alert
/// attached once the layer is on screen. Each button sends its event, and the ViewModel closes the route.
struct NativeAlertView: View {
    let title: String
    var message: String? = nil
    let buttons: [NativeAlertButton]
    @State private var answer = AlertAnswer()

    var body: some View {
        DialogLayer(progress: nil)
            .dialogAlert(title, isPresented: isPresented) {
                ForEach(buttons.indices, id: \.self) { index in
                    let button = buttons[index]
                    Button(button.title, role: button.role) {
                        button.action()
                    }
                    .keyboardShortcut(button.isPreferred ? .defaultAction : nil)
                }
            } message: {
                if let message {
                    Text(message)
                }
            }
    }

    private var isPresented: Binding<Bool> {
        Binding(
            get: { !answer.isAnswered },
            set: { isShown in
                if !isShown {
                    answer.answer()
                }
            }
        )
    }
}
