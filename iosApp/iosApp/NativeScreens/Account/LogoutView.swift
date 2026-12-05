import Observation
import Shared
import SwiftUI

/// Keeps the sign out ViewModel for the dialog's lifetime and follows its state and actions.
@Observable
final class LogoutScreenModel {
    private(set) var state: (any LogoutUiState)? = nil
    private var alertAnswer = AlertAnswer()

    /// The dialog's or sheet's own controller, which a message sent as it closes doesn't count as covering the root.
    @ObservationIgnored weak var screenController: PlatformViewController?
    @ObservationIgnored private let connection = ViewModelConnection<LogoutViewModel> {
        try NativeViewModels.shared.createLogout()
    }

    init() {
        connection.watch { viewModel in
            [
                viewModel.stateWatcher.observe { [weak self] state in self?.receive(state) },
                viewModel.actionWatcher.observe { [weak self] action in self?.handle(action) },
            ]
        }
    }

    /// The confirmation, or after a failed sync the offer to sign out anyway, until the user answers it.
    var isConfirmationShown: Bool {
        get { (state is LogoutUiStateIdle || isPendingChangesError) && !alertAnswer.isAnswered }
        set { if !newValue { alertAnswer.answer() } }
    }

    var isPendingChangesError: Bool {
        state is LogoutUiStatePendingChangesError
    }

    var loadingPhase: LogoutPhase? {
        (state as? LogoutUiStateLoading)?.phase
    }

    func send(_ event: LogoutUiEvent) {
        alertAnswer.answer()
        connection.viewModel?.onEvent(event: event)
    }

    func clear() {
        connection.clear()
    }

    private func receive(_ state: any LogoutUiState) {
        self.state = state
        alertAnswer.reopen()
    }

    /// Both messages show on the root's snackbar: success comes as the dialog closes, and a failure brings the
    /// confirmation back over the screen's center.
    private func handle(_ action: any LogoutUiAction) {
        let strings = AccountText(localization: NativeLocalization.current())
        if action is LogoutUiActionNotifySuccess {
            AccountMessage.show(strings.text("logout_success_message"), isDismissible: false, besides: screenController)
        } else if action is LogoutUiActionShowError {
            // A failure within one frame never shows its loading state, so the state alone can't reopen the alert.
            alertAnswer.reopen()
            NativeSnackbar.shared.show(text: strings.text("logout_error_message"), isDismissible: true)
        }
    }
}

/// The sign out dialog: a system alert to confirm, a progress card while it syncs and ends the session, and the offer
/// to sign out anyway when unsynced changes would be lost.
struct LogoutView: View {
    @Bindable var model: LogoutScreenModel
    @State private var localization = NativeLocalization.current()

    var body: some View {
        let strings = AccountText(localization: localization)
        let isPendingChangesError = model.isPendingChangesError
        DialogLayer(progress: model.loadingPhase.map { DialogProgress(message: strings.logoutProgress($0)) })
            .dialogAlert(
                strings.text(isPendingChangesError ? "logout_pending_changes_error_title" : "logout_title"),
                isPresented: $model.isConfirmationShown
            ) {
                if isPendingChangesError {
                    Button(strings.text("logout_sign_out_anyway"), role: .destructive) {
                        model.send(LogoutUiEventConfirmLogoutClickOnForceLogout.shared)
                    }
                } else {
                    Button(strings.text("logout_confirm"), role: .destructive) {
                        model.send(LogoutUiEventConfirmLogoutClickOnConfirmLogout.shared)
                    }
                }
                Button(strings.text("logout_cancel"), role: .cancel) {
                    model.send(LogoutUiEventOnCancel.shared)
                }
            } message: {
                Text(strings.text(isPendingChangesError ? "logout_pending_changes_error_message" : "logout_message"))
            }
            .environment(\.locale, localization.locale)
            .followingAppLanguage($localization)
    }
}
