import Observation
import Shared
import SwiftUI

/// Keeps the login warning ViewModel for the dialog's lifetime.
@Observable
final class LoginWarningScreenModel {
    /// Why the user is asked to sign in, or nil when Koin couldn't build the ViewModel.
    let reason: LoginWarningReasonKind?
    private var alertAnswer = AlertAnswer()

    @ObservationIgnored private let connection: ViewModelConnection<LoginWarningViewModel>

    init(route: LoginWarningNavRoute) {
        let connection = ViewModelConnection<LoginWarningViewModel> {
            try NativeViewModels.shared.createLoginWarning(route: route)
        }
        self.connection = connection
        reason = connection.viewModel.flatMap { LoginWarningReasonKind(rawValue: $0.reason.key) }
    }

    /// The alert, until the user answers it; the ViewModel then pops the route or opens the login sheet.
    var isAlertShown: Bool {
        get { !alertAnswer.isAnswered }
        set { if !newValue { alertAnswer.answer() } }
    }

    func send(_ event: any LoginWarningUiEvent) {
        alertAnswer.answer()
        connection.viewModel?.onEvent(event: event)
    }

    func clear() {
        connection.clear()
    }
}

/// The login warning dialog: a system alert over the screens below asking the user to sign in first.
struct LoginWarningView: View {
    @Bindable var model: LoginWarningScreenModel
    @State private var localization = NativeLocalization.current()

    var body: some View {
        let strings = LoginText(localization: localization)
        DialogLayer(progress: nil)
            .dialogAlert(strings.text("warning_title"), isPresented: $model.isAlertShown) {
                Button(strings.text("not_now"), role: .cancel) {
                    model.send(LoginWarningUiEventOnDismiss.shared)
                }
                Button(strings.text("log_in")) {
                    model.send(LoginWarningUiEventOnLoginClick.shared)
                }
                .keyboardShortcut(.defaultAction)
            } message: {
                Text(model.reason.map(strings.warningMessage) ?? "")
            }
            .environment(\.locale, localization.locale)
            .followingAppLanguage($localization)
    }
}
