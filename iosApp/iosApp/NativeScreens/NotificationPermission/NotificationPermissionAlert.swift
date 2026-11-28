import Shared
import UIKit
import UserNotifications

/// Maps the notification permission alert to text in the in-app language.
struct NotificationPermissionText: Equatable, LocalizedStringTable {
    static let table = "NotificationPermission"

    let localization: NativeLocalization
}

/// Keeps the notification permission ViewModel while its alert is on screen, and shows the alert its state asks for:
/// first the request, then, once the system says no, the way to the Settings app.
final class NotificationPermissionAlertModel {
    private let connection = ViewModelConnection<NotificationPermissionViewModel> {
        try NativeViewModels.shared.createNotificationPermission()
    }
    /// Weak: the screen keeps this model through its buttons and its dispose, and Compose keeps the screen.
    private weak var screen: NativeAlertScreen?
    private var shownIsFirstTime = true

    static func makeScreen() -> any NativeSheetScreen {
        let model = NotificationPermissionAlertModel()
        let screen = NativeAlertScreen(content: model.makeContent(isFirstTime: true), onDispose: model.clear)
        model.screen = screen
        model.connection.watch { viewModel in
            [
                viewModel.stateWatcher.observe { [weak model] state in model?.show(isFirstTime: state.isFirstTime) },
                viewModel.actionWatcher.observe { [weak model] action in model?.handle(action) },
            ]
        }
        return screen
    }

    private func send(_ event: NotificationPermissionUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    private func clear() {
        connection.clear()
    }

    private func show(isFirstTime: Bool) {
        guard isFirstTime != shownIsFirstTime else { return }
        shownIsFirstTime = isFirstTime
        screen?.show(makeContent(isFirstTime: isFirstTime))
    }

    private func handle(_ action: NotificationPermissionUiAction) {
        switch action {
        case is NotificationPermissionUiActionRequestSystemPermission:
            requestSystemPermission()
        case is NotificationPermissionUiActionOpenNotificationSettings:
            guard let url = URL(string: UIApplication.openNotificationSettingsURLString) else { return }
            UIApplication.shared.open(url)
        default:
            break
        }
    }

    private func requestSystemPermission() {
        UNUserNotificationCenter.current().requestAuthorization(options: [.alert, .sound, .badge]) { granted, _ in
            DispatchQueue.main.async {
                // iOS asks only once: after a refusal only the Settings app turns notifications on.
                self.send(NotificationPermissionUiEventOnPermissionResult(granted: granted, canAskAgain: granted))
            }
        }
    }

    /// An alert can't be tapped away, so the settings step keeps a way out too, unlike the shared dialog.
    private func makeContent(isFirstTime: Bool) -> NativeAlertContent {
        let strings = NotificationPermissionText(localization: .current())
        return NativeAlertContent(
            title: strings.text("title"),
            message: strings.text(isFirstTime ? "explanation" : "settings_message"),
            actions: [
                NativeAlertAction(
                    title: strings.text("decline"),
                    style: .cancel,
                    handler: { self.send(NotificationPermissionUiEventOnDecline.shared) }
                ),
                NativeAlertAction(
                    title: strings.text(isFirstTime ? "accept" : "open_settings"),
                    isPreferred: true,
                    handler: { self.send(NotificationPermissionUiEventOnConfirm.shared) }
                ),
            ]
        )
    }
}
