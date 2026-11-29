import Observation
import Shared
import SwiftUI

/*
 * Kotlin enums reach Swift as classes, so these Swift enums mirror them by `name` to get exhaustive switches.
 */

enum DayTimingKind: String {
    case onTime = "ON_TIME"
    case overdue = "OVERDUE"
    case early = "EARLY"

    init(_ timing: DayTimingState) {
        self = DayTimingKind(rawValue: timing.name) ?? .onTime
    }
}

enum DayReadingCompleteMessageKind: String {
    case offline = "OFFLINE"
    case neverShowConfirmation = "NEVER_SHOW_CONFIRMATION"

    init?(_ message: DayReadingCompleteMessage) {
        self.init(rawValue: message.name)
    }
}

/// Keeps the day reading complete ViewModel for the sheet's lifetime and follows its state and actions.
@Observable
final class DayReadingCompleteScreenModel {
    private(set) var state: (any DayReadingCompleteUiState)? = nil
    /// Shows the offline notice over the sheet, which stays open so the user can try again.
    var isOfflineAlertShown = false

    @ObservationIgnored private let connection: ViewModelConnection<DayReadingCompleteViewModel>

    init(route: DayReadingCompleteNavRoute) {
        connection = ViewModelConnection { try NativeViewModels.shared.createDayReadingComplete(route: route) }
        connection.watch { viewModel in
            [
                viewModel.stateWatcher.observe { [weak self] state in self?.state = state },
                viewModel.actionWatcher.observe { [weak self] action in self?.handle(action) },
            ]
        }
    }

    func send(_ event: any DayReadingCompleteUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    var hasViewModel: Bool {
        connection.hasViewModel
    }

    func clear() {
        connection.clear()
    }

    private func handle(_ action: any DayReadingCompleteUiAction) {
        guard let snackBar = action as? DayReadingCompleteUiActionShowSnackBar,
              let message = DayReadingCompleteMessageKind(snackBar.message)
        else { return }
        switch message {
        case .offline:
            isOfflineAlertShown = true
        case .neverShowConfirmation:
            // The sheet closes with this message, so the shared root's snackbar shows it, as on the Compose sheet.
            let strings = DayReadingCompleteText(localization: NativeLocalization.current())
            NativeSnackbar.shared.show(text: strings.text("never_show_confirmation"), isDismissible: true)
        }
    }
}

/// Builds the day reading complete sheet, which pops its route through the ViewModel when swiped down.
enum DayReadingCompleteScreens {
    static func dayReadingComplete(route: DayReadingCompleteNavRoute) -> any NativeSheetScreen {
        let model = DayReadingCompleteScreenModel(route: route)
        return SwiftUISheetScreen(
            rootView: DayReadingCompleteView(model: model),
            onUserDismiss: viewModelDismissal(hasViewModel: model.hasViewModel) {
                model.send(DayReadingCompleteUiEventOnDismiss.shared)
            },
            onDispose: model.clear
        )
    }
}
