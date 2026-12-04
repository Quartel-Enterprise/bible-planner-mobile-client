import Observation
import Shared
import SwiftUI

/// Keeps the delete progress ViewModel for the dialog's lifetime and follows its state and actions.
@Observable
final class DeleteProgressScreenModel {
    private(set) var state: (any DeleteAllProgressUiState)? = nil
    /// From the last confirmation state, so the alert keeps its text while it leaves for the progress card.
    /// Starts as signed in, the text that never understates what the reset reaches.
    private(set) var isSignedIn = true
    private var confirmationAnswer = AlertAnswer()

    @ObservationIgnored private let connection = ViewModelConnection<DeleteAllProgressViewModel> {
        try NativeViewModels.shared.createDeleteAllProgress()
    }

    init() {
        connection.watch { viewModel in
            [
                viewModel.stateWatcher.observe { [weak self] state in
                    self?.state = state
                    if let idle = state as? DeleteAllProgressUiStateIdle { self?.isSignedIn = idle.isSignedIn }
                    // A failure goes back to idle, which asks again.
                    self?.confirmationAnswer.reopen()
                },
                // A failure within one frame never reports its loading state, so its action asks again too.
                viewModel.actionWatcher.observe { [weak self] action in
                    guard action is DeleteAllProgressUiActionShowError else { return }
                    self?.confirmationAnswer.reopen()
                },
            ]
        }
    }

    var isConfirmationShown: Bool {
        get { state is DeleteAllProgressUiStateIdle && !confirmationAnswer.isAnswered }
        set { if !newValue { confirmationAnswer.answer() } }
    }

    func send(_ event: DeleteAllProgressUiEvent) {
        confirmationAnswer.answer()
        connection.viewModel?.onEvent(event: event)
    }

    func clear() {
        connection.clear()
    }
}

/// The delete all progress dialog: a system alert that lists what goes and what stays, then a progress card until
/// the progress is gone.
struct DeleteProgressView: View {
    @Bindable var model: DeleteProgressScreenModel
    @State private var localization = NativeLocalization.current()

    var body: some View {
        let strings = AccountText(localization: localization)
        DialogLayer(progress: progress(strings))
            .dialogAlert(strings.text("delete_all_progress_title"), isPresented: $model.isConfirmationShown) {
                Button(strings.text("delete_all_progress_confirm"), role: .destructive) {
                    model.send(DeleteAllProgressUiEventOnConfirmDelete.shared)
                }
                Button(strings.text("delete_all_progress_cancel"), role: .cancel) {
                    model.send(DeleteAllProgressUiEventOnCancel.shared)
                }
            } message: {
                Text(consequences(strings))
            }
            .environment(\.locale, localization.locale)
            .followingAppLanguage($localization)
    }

    private func progress(_ strings: AccountText) -> DialogProgress? {
        if model.state is DeleteAllProgressUiStateLoading {
            return DialogProgress(message: strings.text("delete_all_progress_deleting"))
        }
        if model.state is DeleteAllProgressUiStateSuccess {
            return DialogProgress(message: strings.text("delete_all_progress_deleted"), isDone: true)
        }
        return nil
    }

    /// An alert's message is plain text, so the removed and kept items become lines under the intro.
    private func consequences(_ strings: AccountText) -> String {
        // Without an account there is no cloud copy and no account to keep.
        let isSignedIn = model.isSignedIn
        return [
            strings.text(isSignedIn ? "delete_all_progress_message" : "delete_all_progress_message_signed_out"),
            "",
            "– " + strings.text("delete_all_progress_removes_chapters"),
            "– " + strings.text("delete_all_progress_removes_plans"),
            "",
            "✓ " + strings.text(
                isSignedIn ? "delete_all_progress_keeps_account" : "delete_all_progress_keeps_preferences"
            ),
        ].joined(separator: "\n")
    }
}
