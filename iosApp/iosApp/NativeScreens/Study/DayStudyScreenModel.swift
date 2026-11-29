import Observation
import Shared

/// Keeps the day study's ViewModel for the screen's lifetime and follows its state and actions.
@Observable
final class DayStudyScreenModel {
    private(set) var state: DayStudyRouteUiState? = nil
    /// Beside the day on a wide window, where the screen drops its navigation bar and shows its own header.
    private(set) var isWide = false

    @ObservationIgnored private let connection: ViewModelConnection<DayStudyRouteViewModel>

    init(route: DayStudyNavRoute, isWide: Bool) {
        connection = ViewModelConnection { try NativeViewModels.shared.createDayStudy(route: route) }
        connection.watch { viewModel in
            [
                viewModel.stateWatcher.observe { [weak self] state in self?.state = state },
                viewModel.actionWatcher.observe { action in DayStudyScreenModel.handle(action) },
            ]
        }
        self.isWide = isWide
    }

    /// The day study card, which the shared state keeps in a `Loadable` the framework doesn't export.
    var card: DayStudyCardUiModel? {
        state.flatMap { NativeLoadable.shared.valueOrNull(loadable: $0.card) as? DayStudyCardUiModel }
    }

    func send(_ event: any DayStudyRouteUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    func setWideLayout(_ isWide: Bool) {
        self.isWide = isWide
    }

    func clear() {
        connection.clear()
    }

    /// The notices show on the root's snackbar, which the Compose root draws over this screen, as the shared screen's
    /// snackbar does.
    private static func handle(_ action: any DayStudyRouteUiAction) {
        let strings = StudyText(localization: NativeLocalization.current(), bookNames: [:])
        if action is DayStudyRouteUiActionShowLimitReached {
            NativeSnackbar.shared.show(text: strings.text("day_limit_reached"), isDismissible: false)
        } else if let wait = action as? DayStudyRouteUiActionShowWaitForGenerations {
            NativeSnackbar.shared.show(text: strings.waitForGenerations(count: wait.count), isDismissible: false)
        }
    }
}
