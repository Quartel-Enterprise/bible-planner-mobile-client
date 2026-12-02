import Observation
import Shared
import SwiftUI

/// Keeps the rename device ViewModel for the dialog's lifetime and follows its actions.
final class RenameDeviceScreenModel {
    let currentName: String
    /// The dialog's own controller, which a message sent as it closes doesn't count as covering the root.
    weak var screenController: PlatformViewController?
    private let connection: ViewModelConnection<RenameDeviceViewModel>

    init(route: RenameDeviceNavRoute) {
        currentName = route.currentName
        connection = ViewModelConnection { try NativeViewModels.shared.createRenameDevice(route: route) }
        connection.watch { viewModel in
            [viewModel.actionWatcher.observe { [weak self] action in self?.handle(action) }]
        }
    }

    func send(_ event: RenameDeviceUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    func clear() {
        connection.clear()
    }

    /// The rename fails after the dialog closed, so the error shows on the root's snackbar, or over the account
    /// details sheet still open below it.
    private func handle(_ action: any RenameDeviceUiAction) {
        guard action is RenameDeviceUiActionShowError else { return }
        let strings = AccountText(localization: NativeLocalization.current())
        AccountMessage.show(strings.text("rename_device_error"), isDismissible: true, besides: screenController)
    }
}

/// The rename device dialog: a system alert with the device's name in a text field.
struct RenameDeviceView: View {
    let model: RenameDeviceScreenModel
    @State private var localization = NativeLocalization.current()
    @State private var name: String
    @State private var alertAnswer = AlertAnswer()
    /// The rename goes to the server before the route closes, so the layer says so instead of blocking taps unseen.
    @State private var isRenaming = false

    init(model: RenameDeviceScreenModel) {
        self.model = model
        _name = State(initialValue: model.currentName)
    }

    var body: some View {
        let strings = AccountText(localization: localization)
        DialogLayer(progress: isRenaming ? DialogProgress(message: strings.text("rename_device_renaming")) : nil)
            .dialogAlert(strings.text("rename_device_title"), isPresented: isAlertShown) {
                TextField(strings.text("rename_device_name_label"), text: $name)
                Button(strings.text("rename_device_save")) {
                    alertAnswer.answer()
                    isRenaming = true
                    model.send(RenameDeviceUiEventOnConfirmClick(newName: name))
                }
                .disabled(name.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
                Button(strings.text("rename_device_cancel"), role: .cancel) {
                    alertAnswer.answer()
                    model.send(RenameDeviceUiEventOnDismiss.shared)
                }
            } message: {
                EmptyView()
            }
            .environment(\.locale, localization.locale)
            .followingAppLanguage($localization)
    }

    /// Open until the user answers; the ViewModel then closes the route.
    private var isAlertShown: Binding<Bool> {
        Binding(get: { !alertAnswer.isAnswered }, set: { if !$0 { alertAnswer.answer() } })
    }
}
