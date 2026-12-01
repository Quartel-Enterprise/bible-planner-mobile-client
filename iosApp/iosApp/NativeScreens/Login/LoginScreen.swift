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

    @ObservationIgnored private let notifiesResult: Bool
    /// Starts the native sign-in from the states Kotlin remembers in the login entry's composition.
    @ObservationIgnored private var signInLauncher: NativeSignInLauncher? = nil
    /// A provider the ViewModel asked to start before the launcher arrived, started as soon as it does.
    @ObservationIgnored private var pendingProvider: LoginProvider? = nil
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

    func start(_ provider: LoginProvider) {
        // The ViewModel marks the provider as loading as soon as it gets the click, so a second tap is dropped. Read
        // from the ViewModel itself: the watched copy arrives a moment later, and a quick second tap would pass it.
        let current = connection.viewModel?.state.value as? LoginUiState
        guard !isClosing, current?.loadingProvider != provider else { return }
        // The ViewModel answers with StartNativeSignIn, which starts the flow through the entry's launcher.
        send(LoginUiEventSocialLoginClick(provider: provider))
    }

    func onSignInReady(_ launcher: NativeSignInLauncher) {
        signInLauncher = launcher
        if let provider = pendingProvider {
            pendingProvider = nil
            launcher.start(provider: provider)
        }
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
        if let start = action as? LoginUiActionStartNativeSignIn {
            if let signInLauncher {
                signInLauncher.start(provider: start.provider)
            } else {
                pendingProvider = start.provider
            }
            return
        }
        guard notifiesResult,
              let notify = action as? LoginUiActionNotifyLoginResult,
              LoginResultKind(notify.message) == .success else { return }
        let strings = LoginText(localization: .current())
        NativeNotice.show(title: strings.text("result_success"), buttonTitle: strings.text("ok"))
    }
}

/// The login sheet, which Kotlin hands the launcher of the native sign-in its entry remembers and the results it reports.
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

    func onSignInReady(launcher: NativeSignInLauncher) {
        model.onSignInReady(launcher)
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

    /// The shared UI draws it as a dialog, so it is a system alert over a clear layer here.
    static func loginWarning(route: LoginWarningNavRoute) -> any NativeSheetScreen {
        let model = LoginWarningScreenModel(route: route)
        return SwiftUISheetScreen(rootView: LoginWarningView(model: model), style: .dialog, onDispose: model.clear)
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
