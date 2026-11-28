import Observation
import Shared
import SwiftUI
import UIKit

/// Keeps the chapter study's ViewModel for the screen's lifetime and follows its state.
@Observable
final class ChapterStudyScreenModel {
    private(set) var state: ChapterStudyUiState? = nil
    /// Beside the reader on a wide window, where the screen drops its navigation bar.
    private(set) var isWide = false

    @ObservationIgnored private let connection: ViewModelConnection<ChapterStudyViewModel>

    init(route: ChapterStudyNavRoute) {
        connection = ViewModelConnection { try NativeViewModels.shared.createChapterStudy(route: route) }
        connection.watch { viewModel in
            [
                viewModel.stateWatcher.observe { [weak self] state in self?.state = state },
            ]
        }
    }

    func send(_ event: any ChapterStudyUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    func setWideLayout(_ isWide: Bool) {
        self.isWide = isWide
        send(ChapterStudyUiEventOnWidthClassChanged(isWide: isWide))
    }

    func clear() {
        connection.clear()
    }
}

/// Hosts the SwiftUI chapter study in place of the shared entry; Compose disposes it when the entry leaves the back
/// stack.
final class SwiftUIChapterStudyScreen: NativeStudyScreen {
    let viewController: UIViewController
    private let navigationController: UINavigationController
    private let model: ChapterStudyScreenModel

    init(route: ChapterStudyNavRoute) {
        let model = ChapterStudyScreenModel(route: route)
        self.model = model
        let hostingController = UIHostingController(rootView: ChapterStudyView(model: model))
        // A SwiftUI NavigationStack inside the Compose interop view gets a zero leading layout margin,
        // which pins the title to the screen edge; a UIKit navigation controller does not.
        navigationController = UINavigationController(rootViewController: hostingController)
        viewController = navigationController
    }

    /// Beside the reader the chapter is already in sight and back leaves both panes, so the bar goes away.
    func onWideLayoutChange(isWide: Bool) {
        navigationController.setNavigationBarHidden(isWide, animated: false)
        model.setWideLayout(isWide)
    }

    func dispose() {
        model.clear()
    }
}
