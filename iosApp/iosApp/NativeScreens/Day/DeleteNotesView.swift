import Observation
import Shared
import SwiftUI

/// Keeps the delete notes ViewModel for the dialog's lifetime.
@Observable
final class DeleteNotesScreenModel {
    private var alertAnswer = AlertAnswer()

    @ObservationIgnored private let route: DeleteNotesRoute
    @ObservationIgnored private let connection: ViewModelConnection<DeleteNotesViewModel>

    init(route: DeleteNotesRoute) {
        self.route = route
        connection = ViewModelConnection<DeleteNotesViewModel> {
            try NativeViewModels.shared.createDeleteNotes(route: route)
        }
    }

    /// The confirmation, until the user answers it; the ViewModel then deletes the notes and pops the route.
    var isAlertShown: Bool {
        get { !alertAnswer.isAnswered }
        set { if !newValue { alertAnswer.answer() } }
    }

    func send(_ event: any DeleteNotesUiEvent) {
        alertAnswer.answer()
        guard let viewModel = connection.viewModel else {
            // Without a ViewModel nothing would pop the route, and its clear layer would stay over the screen.
            NativeNavigator.shared.navigateBackFrom(route: route)
            return
        }
        viewModel.onEvent(event: event)
    }

    func clear() {
        connection.clear()
    }
}

/// The delete notes dialog: a system alert over the day asking to confirm before its notes are deleted.
struct DeleteNotesView: View {
    @Bindable var model: DeleteNotesScreenModel
    @State private var localization = NativeLocalization.current()

    var body: some View {
        let strings = DayText(localization: localization, bookNames: [:])
        DialogLayer(progress: nil)
            .dialogAlert(strings.text("delete_notes_title"), isPresented: $model.isAlertShown) {
                Button(strings.text("delete"), role: .destructive) {
                    model.send(DeleteNotesUiEventOnConfirmDelete.shared)
                }
                Button(strings.text("cancel"), role: .cancel) {
                    model.send(DeleteNotesUiEventOnCancel.shared)
                }
            } message: {
                Text(strings.text("delete_notes_message"))
            }
            .environment(\.locale, localization.locale)
            .followingAppLanguage($localization)
    }
}

/// Builds the day's dialog routes the shared UI draws as dialogs, shown here as system alerts.
enum DayDialogScreens {
    static func deleteNotes(route: DeleteNotesRoute) -> any NativeSheetScreen {
        let model = DeleteNotesScreenModel(route: route)
        // An alert can't be swiped away: it only closes through its buttons, which reach the ViewModel.
        return SwiftUISheetScreen(rootView: DeleteNotesView(model: model), style: .dialog, onDispose: model.clear)
    }
}
