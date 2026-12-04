import Observation
import Shared
import SwiftUI

/// Keeps the login sync nudge ViewModel for the sheet's lifetime and follows its "don't show again" choice.
@Observable
final class LoginSyncNudgeScreenModel {
    private(set) var isDontShowAgainOn = false
    /// The ViewModel saves the choice before it closes the sheet, so a second close meanwhile (a tap or a swipe down)
    /// would pop the screen below.
    private(set) var isClosing = false

    @ObservationIgnored private let connection = ViewModelConnection<LoginSyncNudgeViewModel> {
        try NativeViewModels.shared.createLoginSyncNudge()
    }

    init() {
        connection.watch { viewModel in
            [viewModel.dontShowAgainWatcher.observe { [weak self] isOn in self?.isDontShowAgainOn = isOn.boolValue }]
        }
    }

    func send(_ event: LoginSyncNudgeUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    func close(with event: LoginSyncNudgeUiEvent) {
        guard !isClosing else { return }
        isClosing = true
        send(event)
    }

    var hasViewModel: Bool {
        connection.hasViewModel
    }

    func clear() {
        connection.clear()
    }
}

/// Offers to log in after a change saved only on this device, with a switch to stop offering it.
struct LoginSyncNudgeView: View {
    let model: LoginSyncNudgeScreenModel
    @State private var localization = NativeLocalization.current()

    var body: some View {
        let strings = LoginText(localization: localization)
        ScrollView {
            VStack(spacing: 16) {
                Image(systemName: "icloud.and.arrow.up")
                    .font(.largeTitle)
                    .foregroundStyle(.tint)
                    .accessibilityHidden(true)
                Text(strings.text("sync_nudge_title"))
                    .font(.title2.bold())
                    .multilineTextAlignment(.center)
                    .accessibilityAddTraits(.isHeader)
                Text(strings.text("sync_nudge_message"))
                    .foregroundStyle(.secondary)
                    .multilineTextAlignment(.center)
                Toggle(strings.text("sync_nudge_dont_show_again"), isOn: Binding(
                    get: { model.isDontShowAgainOn },
                    set: { model.send(LoginSyncNudgeUiEventOnDontShowAgainToggled(isChecked: $0)) }
                ))
                .tint(.accentColor)
                Button {
                    model.close(with: LoginSyncNudgeUiEventOnLoginClick.shared)
                } label: {
                    Text(strings.text("log_in"))
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(.borderedProminent)
                .controlSize(.large)
                Button(strings.text("not_now")) {
                    model.close(with: LoginSyncNudgeUiEventOnNotNow.shared)
                }
            }
            .disabled(model.isClosing)
            .padding(24)
        }
        .environment(\.locale, localization.locale)
        .followingAppLanguage($localization)
    }
}
