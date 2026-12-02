import Observation
import Shared
import SwiftUI

/// Keeps the edit name ViewModel for the dialog's lifetime and follows its state and actions.
@Observable
final class EditNameScreenModel {
    /// The name to start from, once the profile has loaded: empty when the account has none.
    private(set) var initialName: String? = nil

    /// The dialog's or sheet's own controller, which a message sent as it closes doesn't count as covering the root.
    @ObservationIgnored weak var screenController: PlatformViewController?
    @ObservationIgnored private let routeExit = RouteExit()
    @ObservationIgnored private let connection = ViewModelConnection<EditNameViewModel> {
        try NativeViewModels.shared.createEditName()
    }

    init() {
        connection.watch { viewModel in
            [
                viewModel.stateWatcher.observe { [weak self] state in self?.receive(state) },
                viewModel.actionWatcher.observe { [weak self] action in
                    guard action is EditNameUiActionNotifyNameUpdated else { return }
                    let strings = AccountText(localization: NativeLocalization.current())
                    AccountMessage.show(
                        strings.text("edit_profile_name_updated"),
                        isDismissible: true,
                        besides: self?.screenController
                    )
                },
            ]
        }
    }

    func save(_ name: String) {
        connection.viewModel?.onEvent(event: EditNameUiEventOnSaveClick(name: name))
    }

    /// Once only: a second cancel while the dialog slides away would pop the screen below it. Without a ViewModel the
    /// dialog still closes, as nothing else could close it.
    func cancel() {
        routeExit.leave {
            guard let viewModel = connection.viewModel else {
                NativeNavigator.shared.navigateBackFrom(route: EditNameNavRoute.shared)
                return
            }
            viewModel.onEvent(event: EditNameUiEventOnCancel.shared)
        }
    }

    func clear() {
        connection.clear()
    }

    private func receive(_ state: EditNameUiState) {
        guard initialName == nil, !NativeLoadable.shared.isLoading(loadable: state.currentName) else { return }
        initialName = NativeLoadable.shared.valueOrNull(loadable: state.currentName) as? String ?? ""
    }
}

/// The edit name dialog: a system alert with the account's name in a text field, opened once the name has loaded.
struct EditNameView: View {
    /// The longest name the shared dialog accepts.
    private let maxNameLength = 50

    let model: EditNameScreenModel
    @State private var localization = NativeLocalization.current()
    @State private var name = ""
    @State private var alertAnswer = AlertAnswer()

    var body: some View {
        let strings = AccountText(localization: localization)
        DialogLayer(progress: nil)
            .dialogAlert(strings.text("edit_profile_name_title"), isPresented: isAlertShown) {
                TextField(strings.text("edit_profile_name_placeholder"), text: $name)
                    #if os(iOS)
                    .textContentType(.name)
                    #endif
                Button(strings.text("edit_profile_save")) {
                    alertAnswer.answer()
                    model.save(name)
                }
                .disabled(name.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
                Button(strings.text("edit_profile_cancel"), role: .cancel) {
                    alertAnswer.answer()
                    model.cancel()
                }
            } message: {
                Text(strings.text("edit_profile_name_subtitle"))
            }
            .onChange(of: model.initialName, initial: true) { _, initialName in
                if let initialName { name = initialName }
            }
            .onChange(of: name) { _, typed in
                if typed.count > maxNameLength { name = String(typed.prefix(maxNameLength)) }
            }
            .environment(\.locale, localization.locale)
            .followingAppLanguage($localization)
    }

    /// Open from the moment the name has loaded until the user answers.
    private var isAlertShown: Binding<Bool> {
        Binding(
            get: { model.initialName != nil && !alertAnswer.isAnswered },
            set: { if !$0 { alertAnswer.answer() } }
        )
    }
}
