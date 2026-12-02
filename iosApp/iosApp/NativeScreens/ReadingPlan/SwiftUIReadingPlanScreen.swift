import Observation
import Shared
import SwiftUI

/// What `ReadingPlanView` reads and sends: the live ViewModel's model in the app, a fixed state in the store screenshots.
protocol ReadingPlanModel: AnyObject {
    var state: (any ReadingPlanUiState)? { get }
    var isShowingNoProgressAlert: Bool { get set }
    func send(_ event: ReadingPlanUiEvent)
}

/// Keeps the reading plan's ViewModel for the screen's lifetime and follows its state and actions.
@Observable
final class ReadingPlanScreenModel: ReadingPlanModel {
    private(set) var state: (any ReadingPlanUiState)? = nil
    var isShowingNoProgressAlert = false

    @ObservationIgnored private let connection = ViewModelConnection<ReadingPlanViewModel> {
        try NativeViewModels.shared.createReadingPlan()
    }

    init() {
        connection.watch { viewModel in
            [
                viewModel.stateWatcher.observe { [weak self] state in self?.state = state },
                viewModel.actionWatcher.observe { [weak self] action in self?.handle(action) },
            ]
        }
    }

    func send(_ event: ReadingPlanUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    /// Ends the screen: stops watching and clears the ViewModel, which cancels its work.
    func clear() {
        connection.clear()
    }

    private func handle(_ action: ReadingPlanUiAction) {
        if action is ReadingPlanUiActionShowNoProgressToDelete {
            isShowingNoProgressAlert = true
        } else if let openLink = action as? ReadingPlanUiActionOpenLink, let url = URL(string: openLink.url) {
            PlatformActions.open(url)
        }
    }
}

/// Builds the SwiftUI reading plan inside the shared Plans tab; Compose disposes it when the tab goes away for good.
enum ReadingPlanScreens {
    static func readingPlan() -> any NativeScreen {
        let model = ReadingPlanScreenModel()
        return SwiftUITabScreen(rootView: ReadingPlanView(model: model), onDispose: model.clear)
    }
}
