import Observation
import Shared
import SwiftUI

/// Keeps the delete account ViewModel for the sheet's lifetime and follows its state and actions.
@Observable
final class DeleteAccountScreenModel {
    private(set) var state: DeleteAccountUiState? = nil
    var isErrorShown = false

    /// The dialog's or sheet's own controller, which a message sent as it closes doesn't count as covering the root.
    @ObservationIgnored weak var screenController: PlatformViewController?
    @ObservationIgnored private let connection = ViewModelConnection<DeleteAccountViewModel> {
        try NativeViewModels.shared.createDeleteAccount()
    }

    init() {
        connection.watch { viewModel in
            [
                viewModel.stateWatcher.observe { [weak self] state in self?.state = state },
                viewModel.actionWatcher.observe { [weak self] action in self?.handle(action) },
            ]
        }
    }

    /// Nothing is running: the sheet can be cancelled or swiped away.
    var isIdle: Bool {
        state.map { $0.status is DeleteAccountUiStatusIdle } ?? true
    }

    func send(_ event: DeleteAccountUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    var hasViewModel: Bool {
        connection.hasViewModel
    }

    func clear() {
        connection.clear()
    }

    /// A failure keeps the sheet open, so it shows there; success comes as the sheet closes, on the root's snackbar.
    private func handle(_ action: any DeleteAccountUiAction) {
        if action is DeleteAccountUiActionShowError {
            isErrorShown = true
        } else if action is DeleteAccountUiActionNotifySuccess {
            let strings = AccountText(localization: NativeLocalization.current())
            AccountMessage.show(
                strings.text("delete_account_success_message"),
                isDismissible: false,
                besides: screenController
            )
        }
    }
}

/// The delete account sheet: what is deleted, the Pro subscription to cancel first, and the keyword to type before
/// deleting; then the deletion's progress until the account is gone.
struct DeleteAccountView: View {
    @Bindable var model: DeleteAccountScreenModel
    @State private var localization = NativeLocalization.current()

    var body: some View {
        let strings = AccountText(localization: localization)
        NavigationStack {
            Group {
                if let state = model.state, model.isIdle {
                    DeleteAccountForm(state: state, strings: strings, onEvent: model.send)
                } else if let state = model.state {
                    DeleteAccountProgress(status: state.status, strings: strings)
                } else {
                    ProgressView()
                }
            }
            .navigationTitle(strings.text("delete_account_title"))
            .inlineNavigationTitle()
            .toolbar {
                if model.isIdle {
                    ToolbarItem(placement: .cancellationAction) {
                        Button(strings.text("delete_account_cancel")) {
                            model.send(DeleteAccountUiEventOnCancel.shared)
                        }
                    }
                }
            }
        }
        .alert(strings.text("delete_account_error_message"), isPresented: $model.isErrorShown) {
            Button(strings.text("ok"), role: .cancel) {}
        }
        .environment(\.locale, localization.locale)
        .followingAppLanguage($localization)
    }
}

private struct DeleteAccountForm: View {
    let state: DeleteAccountUiState
    let strings: AccountText
    let onEvent: (DeleteAccountUiEvent) -> Void

    /// What the user types; each change goes to the ViewModel, which says when it matches the keyword.
    @State private var confirmationText = ""

    var body: some View {
        Form {
            Section {
                Label {
                    Text(strings.text("delete_account_message"))
                } icon: {
                    Image(systemName: "person.crop.circle.badge.xmark")
                        .foregroundStyle(.secondary)
                }
                removedRow("delete_account_removes_progress")
                removedRow("delete_account_removes_notes")
                removedRow("delete_account_removes_preferences")
            } footer: {
                Text(strings.text("delete_account_servers_note"))
            }
            if let store = state.subscriptionStore {
                Section {
                    Label(strings.subscriptionWarning(store), systemImage: "info.circle")
                        .font(.subheadline)
                }
            }
            if let keyword = state.confirmationKeyword {
                Section {
                    TextField(keyword, text: $confirmationText)
                        #if os(iOS)
                        .textInputAutocapitalization(.characters)
                        #endif
                        .autocorrectionDisabled()
                        .submitLabel(.done)
                } header: {
                    Text(strings.format("delete_account_confirmation_label", keyword))
                        .textCase(nil)
                }
            }
            Section {
                Button(role: .destructive) {
                    onEvent(DeleteAccountUiEventOnConfirmDelete.shared)
                } label: {
                    Text(strings.text("delete_account_confirm"))
                        .frame(maxWidth: .infinity)
                }
                .disabled(!state.isConfirmEnabled)
            }
        }
        .onAppear { confirmationText = state.confirmationText }
        .onChange(of: confirmationText) { _, text in
            onEvent(DeleteAccountUiEventOnConfirmationTextChange(text: text))
        }
    }

    private func removedRow(_ key: String) -> some View {
        Label {
            Text(strings.text(key))
        } icon: {
            // Neutral: on this sheet red is the button that deletes.
            Image(systemName: "minus.circle")
                .foregroundStyle(.secondary)
        }
    }
}

/// The deletion running, or its checkmark for the moment before the sheet closes.
private struct DeleteAccountProgress: View {
    let status: any DeleteAccountUiStatus
    let strings: AccountText

    var body: some View {
        VStack(spacing: 16) {
            if let deleting = status as? DeleteAccountUiStatusDeleting {
                ProgressView()
                    .controlSize(.large)
                Text(strings.deleteAccountProgress(deleting.phase))
            } else {
                Image(systemName: "checkmark.circle.fill")
                    .font(.system(size: 44))
                    .foregroundStyle(Color.accentColor)
                    .accessibilityHidden(true)
                Text(strings.text("delete_account_deleted"))
            }
        }
        .multilineTextAlignment(.center)
        .padding()
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .accessibilityElement(children: .combine)
    }
}
