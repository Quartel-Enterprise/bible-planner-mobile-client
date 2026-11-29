import Observation
import Shared
import SwiftUI
import UIKit

/// Keeps the login ViewModel for the sheet's lifetime, follows its state and starts the shared sign-in flow.
@Observable
final class LoginScreenModel {
    private(set) var state: LoginUiState? = nil
    /// Set once "Not now" or a swipe closes the sheet, so a second one doesn't pop another route.
    private(set) var isClosing = false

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
        // The ViewModel marks the provider as loading as soon as it gets the click, so a second tap is dropped. Read
        // from the ViewModel itself: the watched copy arrives a moment later, and a quick second tap would pass it.
        let current = connection.viewModel?.state.value as? LoginUiState
        guard !isClosing,
              current?.loadingProvider != provider,
              let event = signIn?.createClickEvent(provider: provider)
        else {
            return
        }
        send(event)
    }

    func close(with event: LoginUiEvent) {
        guard !isClosing else { return }
        isClosing = true
        send(event)
    }

    func send(_ event: LoginUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    var hasViewModel: Bool {
        connection.hasViewModel
    }

    func clear() {
        connection.clear()
    }

    /// The sheet closes as soon as the user signs in, so the success shows over whatever stays on screen, native sheets
    /// included. A failure keeps the sheet open, which already shows the error.
    private func handle(_ action: LoginUiAction) {
        guard notifiesResult,
              let notify = action as? LoginUiActionNotifyLoginResult,
              LoginResultKind(notify.message) == .success else { return }
        let strings = LoginText(localization: .current())
        NativeNotice.show(title: strings.text("result_success"), buttonTitle: strings.text("ok"))
    }
}

/// The login sheet, which Kotlin hands the sign-in states it remembers and the results they report.
final class SwiftUILoginScreen: SwiftUISheetScreen, NativeLoginScreen {
    private let model: LoginScreenModel

    init(route: LoginNavRoute) {
        let model = LoginScreenModel(notifiesResult: route.notifyResultViaSnackbar)
        self.model = model
        // The designated init, since a subclass can't call the convenience one that builds the presenter.
        super.init(
            presenter: NativeSheetPresenter(
                rootView: LoginView(model: model),
                onUserDismiss: viewModelDismissal(hasViewModel: model.hasViewModel) {
                    model.close(with: LoginUiEventDismissClick.shared)
                }
            ),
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
            style: .sheet(detents: [.medium()]),
            onUserDismiss: viewModelDismissal(hasViewModel: model.hasViewModel) {
                model.close(with: LoginSyncNudgeUiEventOnDismiss.shared)
            },
            onDispose: model.clear
        )
    }
}
