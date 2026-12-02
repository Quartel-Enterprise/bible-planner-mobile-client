import Observation
import Shared
import SwiftUI
#if os(iOS)
import UIKit
#endif
import UserNotifications

/// Maps the notification permission alert to text in the in-app language.
struct NotificationPermissionText: Equatable, LocalizedStringTable {
    static let table = "NotificationPermission"

    let localization: NativeLocalization
}

/// Keeps the notification permission ViewModel while its dialog is on screen, and follows the step its state asks
/// for: first the request, then, once the system says no, the way to the Settings app.
@Observable
final class NotificationPermissionScreenModel {
    private(set) var isFirstTime = true
    private var alertAnswer = AlertAnswer()

    @ObservationIgnored private let connection = ViewModelConnection<NotificationPermissionViewModel> {
        try NativeViewModels.shared.createNotificationPermission()
    }

    init() {
        connection.watch { viewModel in
            [
                viewModel.stateWatcher.observe { [weak self] state in self?.receive(isFirstTime: state.isFirstTime) },
                viewModel.actionWatcher.observe { [weak self] action in self?.handle(action) },
            ]
        }
    }

    /// The alert of the current step, until the user answers it; the settings step opens it again.
    var isAlertShown: Bool {
        get { !alertAnswer.isAnswered }
        set { if !newValue { alertAnswer.answer() } }
    }

    func send(_ event: NotificationPermissionUiEvent) {
        alertAnswer.answer()
        connection.viewModel?.onEvent(event: event)
    }

    func clear() {
        connection.clear()
    }

    private func receive(isFirstTime: Bool) {
        guard isFirstTime != self.isFirstTime else { return }
        self.isFirstTime = isFirstTime
        alertAnswer.reopen()
    }

    private func handle(_ action: NotificationPermissionUiAction) {
        switch action {
        case is NotificationPermissionUiActionRequestSystemPermission:
            requestSystemPermission()
        case is NotificationPermissionUiActionOpenNotificationSettings:
            #if os(iOS)
            guard let url = URL(string: UIApplication.openNotificationSettingsURLString) else { return }
            #else
            // The Mac's Notifications settings pane; the app has no page of its own there until it asks once.
            guard let url = URL(string: "x-apple.systempreferences:com.apple.Notifications-Settings.extension") else {
                return
            }
            #endif
            PlatformActions.open(url)
        default:
            break
        }
    }

    private func requestSystemPermission() {
        UNUserNotificationCenter.current().requestAuthorization(options: [.alert, .sound, .badge]) { granted, _ in
            DispatchQueue.main.async {
                // iOS asks only once: after a refusal only the Settings app turns notifications on.
                self.connection.viewModel?.onEvent(
                    event: NotificationPermissionUiEventOnPermissionResult(granted: granted, canAskAgain: granted)
                )
            }
        }
    }
}

/// The notification permission dialog: a system alert over a clear layer. An alert can't be tapped away, so the
/// settings step keeps a way out too, unlike the shared dialog.
struct NotificationPermissionView: View {
    @Bindable var model: NotificationPermissionScreenModel
    @State private var localization = NativeLocalization.current()

    var body: some View {
        let strings = NotificationPermissionText(localization: localization)
        let isFirstTime = model.isFirstTime
        DialogLayer(progress: nil)
            .dialogAlert(strings.text("title"), isPresented: $model.isAlertShown) {
                Button(strings.text("decline"), role: .cancel) {
                    model.send(NotificationPermissionUiEventOnDecline.shared)
                }
                Button(strings.text(isFirstTime ? "accept" : "open_settings")) {
                    model.send(NotificationPermissionUiEventOnConfirm.shared)
                }
                .keyboardShortcut(.defaultAction)
            } message: {
                Text(strings.text(isFirstTime ? "explanation" : "settings_message"))
            }
            .environment(\.locale, localization.locale)
            .followingAppLanguage($localization)
    }
}

/// Builds the notification permission dialog with its own screen model.
enum NotificationPermissionScreens {
    static func notificationPermission() -> any NativeSheetScreen {
        let model = NotificationPermissionScreenModel()
        return SwiftUISheetScreen(
            rootView: NotificationPermissionView(model: model),
            style: .dialog,
            onDispose: model.clear
        )
    }
}
