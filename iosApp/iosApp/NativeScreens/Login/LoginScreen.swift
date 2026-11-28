import Observation
import Shared
import SwiftUI
import UIKit

/// Keeps the login ViewModel for the sheet's lifetime, follows its state and starts the shared sign-in flow.
@Observable
final class LoginScreenModel {
    private(set) var state: LoginUiState? = nil

    @ObservationIgnored private var signIn: NativeLoginSignIn? = nil
    @ObservationIgnored private let notifiesResult: Bool
    @ObservationIgnored private let connection = ViewModelConnection<LoginViewModel> {
        try NativeViewModels.shared.createLogin()
    }

    init(notifiesResult: Bool) {
        self.notifiesResult = notifiesResult
        connection.watch { viewModel in
            [
                viewModel.stateWatcher.observe { [weak self] state in self?.state = state },
                viewModel.actionWatcher.observe { [weak self] action in self?.handle(action) },
            ]
        }
    }

    /// The sign-in states Kotlin remembers in the login entry's composition, ready once that entry composes.
    func onSignInReady(_ signIn: NativeLoginSignIn) {
        self.signIn = signIn
    }

    func start(_ provider: LoginProvider) {
        // The ViewModel marks the provider as loading as soon as it gets the click, so a second tap is dropped.
        guard state?.loadingProvider != provider, let event = signIn?.createClickEvent(provider: provider) else {
            return
        }
        send(event)
    }

    func send(_ event: LoginUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    func clear() {
        connection.clear()
    }

    /// The sheet closes as soon as the user signs in, so the result shows in the Compose root's snackbar.
    private func handle(_ action: LoginUiAction) {
        guard notifiesResult,
              let notify = action as? LoginUiActionNotifyLoginResult,
              let result = LoginResultKind(notify.message) else { return }
        NativeSnackbar.shared.show(text: LoginText(localization: .current()).resultMessage(result))
    }
}

/// The login sheet, which Kotlin hands the sign-in states it remembers and the results they report.
final class SwiftUILoginScreen: SwiftUISheetScreen, NativeLoginScreen {
    private let model: LoginScreenModel

    init(route: LoginNavRoute) {
        let model = LoginScreenModel(notifiesResult: route.notifyResultViaSnackbar)
        self.model = model
        super.init(
            rootView: LoginView(model: model),
            onUserDismiss: { model.send(LoginUiEventDismissClick.shared) },
            onDispose: model.clear
        )
    }

    func onSignInReady(signIn: NativeLoginSignIn) {
        model.onSignInReady(signIn)
    }

    func onSignInResult(event: LoginUiEvent) {
        model.send(event)
    }
}

/// Builds the login sheet and the dialogs that lead to it, each with its own ViewModel.
enum LoginScreens {
    static func login(route: LoginNavRoute) -> any NativeLoginScreen {
        SwiftUILoginScreen(route: route)
    }

    static func loginWarning(route: LoginWarningNavRoute) -> any NativeSheetScreen {
        let connection = ViewModelConnection<LoginWarningViewModel> {
            try NativeViewModels.shared.createLoginWarning(route: route)
        }
        let send: (LoginWarningUiEvent) -> Void = { event in connection.viewModel?.onEvent(event: event) }
        let strings = LoginText(localization: .current())
        let reason = connection.viewModel.flatMap { LoginWarningReasonKind(rawValue: $0.reason.key) }
        let content = NativeAlertContent(
            title: strings.text("warning_title"),
            message: reason.map(strings.warningMessage) ?? "",
            actions: [
                NativeAlertAction(
                    title: strings.text("not_now"),
                    style: .cancel,
                    handler: { send(LoginWarningUiEventOnDismiss.shared) }
                ),
                NativeAlertAction(
                    title: strings.text("log_in"),
                    isPreferred: true,
                    handler: { send(LoginWarningUiEventOnLoginClick.shared) }
                ),
            ]
        )
        return NativeAlertScreen(content: content, onDispose: connection.clear)
    }

    static func loginSyncNudge() -> any NativeSheetScreen {
        let model = LoginSyncNudgeScreenModel()
        return SwiftUISheetScreen(
            rootView: LoginSyncNudgeView(model: model),
            detents: [.medium()],
            onUserDismiss: { model.close(with: LoginSyncNudgeUiEventOnDismiss.shared) },
            onDispose: model.clear
        )
    }
}
