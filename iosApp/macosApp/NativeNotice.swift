import AppKit
import Shared
import SwiftUI

/// A message that outlives the screen sending it, such as a result once its sheet closes: an alert of its own, over
/// everything, native sheets included, which would cover the root's snackbar.
enum NativeNotice {
    static func show(title: String, buttonTitle: String) {
        let alert = NSAlert()
        alert.messageText = title
        alert.addButton(withTitle: buttonTitle)
        // A sheet still closing would end an alert attached to it, so it shows on its own over the app.
        alert.runModal()
    }
}

/// A message a closing screen leaves behind: the root's snackbar, or a `NativeNotice` while a sheet other than the
/// screen's own stays over the window, since the snackbar would sit under it.
enum NativeMessage {
    /// `screen` is the controller of the screen sending it, which is on its way out and doesn't count.
    static func show(_ text: String, isDismissible: Bool, buttonTitle: String, besides screen: NSViewController?) {
        if isNativeSheetOpen(besides: screen) {
            NativeNotice.show(title: text, buttonTitle: buttonTitle)
        } else {
            NativeSnackbar.shared.show(text: text, isDismissible: isDismissible)
        }
    }

    private static func isNativeSheetOpen(besides screen: NSViewController?) -> Bool {
        let appWindow = NSApplication.shared.mainWindow ?? NSApplication.shared.windows.first { $0.isVisible }
        var sheet = appWindow?.attachedSheet
        while let window = sheet {
            if window.contentViewController !== screen {
                return true
            }
            sheet = window.attachedSheet
        }
        return false
    }
}

/// One button of an alert a dialog route shows on the Mac.
struct NativeAlertButton {
    let title: String
    var role: ButtonRole? = nil
    let action: () -> Void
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
