import Observation
import Shared
import SwiftUI

/// Keeps the delete Bible version ViewModel for the dialog's lifetime and follows its state.
@Observable
final class DeleteVersionScreenModel {
    private(set) var state: (any DeleteVersionUiState)? = nil
    private var alertAnswer = AlertAnswer()

    /// The dialog's own controller, which presents the alert.
    @ObservationIgnored weak var screenController: PlatformViewController?
    @ObservationIgnored private let route: DeleteVersionNavRoute
    @ObservationIgnored private let connection: ViewModelConnection<DeleteVersionViewModel>

    init(route: DeleteVersionNavRoute) {
        self.route = route
        connection = ViewModelConnection<DeleteVersionViewModel> {
            try NativeViewModels.shared.createDeleteVersion(route: route)
        }
        connection.watch { viewModel in
            [viewModel.stateWatcher.observe { [weak self] state in self?.receive(state) }]
        }
    }

    var isDeleting: Bool {
        state is DeleteVersionUiStateLoading
    }

    /// The confirmation, until the user answers it, and again after a failed deletion, as the Compose dialog does.
    var isConfirmationShown: Bool {
        get { !isDeleting && !alertAnswer.isAnswered }
        set { if !newValue { alertAnswer.answer() } }
    }

    func send(_ event: any DeleteVersionUiEvent) {
        alertAnswer.answer()
        connection.send(orLeave: route) { viewModel in viewModel.onEvent(event: event) }
    }

    func clear() {
        connection.clear()
    }

    /// The watch runs on `Main.immediate`, so the confirm's loading state arrives before its deletion can fail: a
    /// failure always comes back as a new idle state, which asks again.
    private func receive(_ state: any DeleteVersionUiState) {
        self.state = state
        guard state is DeleteVersionUiStateIdle else { return }
        reopenWhenAlertIsGone(runLoopTurnsLeft: Self.maxRunLoopTurns)
    }

    /// Turns of the run loop to wait for a dismissal UIKit gave no coordinator for, before asking again anyway.
    private static let maxRunLoopTurns = 10

    /// Asks again once the answered alert has finished sliding away, following its transition rather than a timer:
    /// UIKit drops an alert presented while the previous one is still being dismissed, which would leave the clear
    /// layer over the sheet with nothing to answer.
    private func reopenWhenAlertIsGone(runLoopTurnsLeft: Int) {
        #if os(macOS)
        // AppKit ends the alert's sheet at once, so the next turn of the run loop finds it gone.
        DispatchQueue.main.async { [weak self] in self?.alertAnswer.reopen() }
        #else
        guard let alert = screenController?.presentedViewController, runLoopTurnsLeft > 0 else {
            alertAnswer.reopen()
            return
        }
        if let coordinator = alert.transitionCoordinator {
            coordinator.animate(alongsideTransition: nil) { [weak self] _ in
                self?.reopenWhenAlertIsGone(runLoopTurnsLeft: runLoopTurnsLeft - 1)
            }
        } else {
            // SwiftUI starts the dismissal on a later turn of the run loop.
            DispatchQueue.main.async { [weak self] in
                self?.reopenWhenAlertIsGone(runLoopTurnsLeft: runLoopTurnsLeft - 1)
            }
        }
        #endif
    }
}

/// The delete Bible version dialog: a system alert over the Bible version sheet to confirm, and a progress card while
/// the downloaded version is deleted.
struct DeleteVersionView: View {
    @Bindable var model: DeleteVersionScreenModel
    @State private var localization = NativeLocalization.current()

    var body: some View {
        let strings = BibleVersionText(localization: localization)
        DialogLayer(progress: model.isDeleting ? DialogProgress(message: strings.text("delete_version_progress")) : nil)
            .dialogAlert(strings.text("delete_version_title"), isPresented: $model.isConfirmationShown) {
                Button(strings.text("delete"), role: .destructive) {
                    model.send(DeleteVersionUiEventOnConfirmDelete.shared)
                }
                Button(strings.text("cancel"), role: .cancel) {
                    model.send(DeleteVersionUiEventOnCancel.shared)
                }
            } message: {
                Text(strings.text("delete_version_message"))
            }
            .environment(\.locale, localization.locale)
            .followingAppLanguage($localization)
    }
}

extension BibleVersionScreens {
    /// The shared UI draws it as a dialog, so it is a system alert here, stacked on the Bible version sheet.
    static func deleteVersion(route: DeleteVersionNavRoute) -> any NativeSheetScreen {
        let model = DeleteVersionScreenModel(route: route)
        // An alert can't be swiped away: it only closes through its buttons, which reach the ViewModel.
        let screen = SwiftUISheetScreen(rootView: DeleteVersionView(model: model), style: .dialog, onDispose: model.clear)
        model.screenController = screen.viewController
        return screen
    }
}
