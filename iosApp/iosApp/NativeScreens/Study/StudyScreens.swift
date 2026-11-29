import Shared
import SwiftUI
import UIKit

/// The chapter study's ViewModel needs nothing beyond its state and events; the host sends its width.
typealias ChapterStudyScreenModel =
    NativeScreenModel<ChapterStudyViewModel, ChapterStudyUiState, any ChapterStudyUiEvent>

/// Builds the chapter study and the day study, each with the model that keeps its ViewModel.
enum StudyScreens {
    static func chapterStudy(route: ChapterStudyNavRoute) -> any NativeWideLayoutScreen {
        let model = ChapterStudyScreenModel(
            { try NativeViewModels.shared.createChapterStudy(route: route) },
            deliver: { viewModel, event in viewModel.onEvent(event: event) }
        )
        model.followState { viewModel, onEach in viewModel.stateWatcher.observe(onEach: onEach) }
        return SwiftUIStudyScreen(
            rootView: ChapterStudyView(model: model),
            onWideLayoutChange: { isWide in model.send(ChapterStudyUiEventOnWidthClassChanged(isWide: isWide)) },
            onDispose: model.clear
        )
    }

    static func dayStudy(route: DayStudyNavRoute) -> any NativeWideLayoutScreen {
        let model = DayStudyScreenModel(route: route)
        return SwiftUIStudyScreen(
            rootView: DayStudyView(model: model),
            onWideLayoutChange: model.setWideLayout,
            onDispose: model.clear
        )
    }
}

/// Hosts a SwiftUI study in place of its shared entry; Compose disposes it when the entry leaves the back stack.
final class SwiftUIStudyScreen: NativeWideLayoutScreen {
    let viewController: UIViewController
    private let navigationController: UINavigationController
    private let onWideLayout: (Bool) -> Void
    private let onDispose: () -> Void

    init(rootView: some View, onWideLayoutChange: @escaping (Bool) -> Void, onDispose: @escaping () -> Void) {
        // A SwiftUI NavigationStack inside the Compose interop view gets a zero leading layout margin,
        // which pins the title to the screen edge; a UIKit navigation controller does not.
        navigationController = UINavigationController(rootViewController: UIHostingController(rootView: rootView))
        viewController = navigationController
        onWideLayout = onWideLayoutChange
        self.onDispose = onDispose
    }

    /// Beside the reader or the day, what the study explains is already in sight and back leaves both panes, so the
    /// bar goes away.
    func onWideLayoutChange(isWide: Bool) {
        navigationController.setNavigationBarHidden(isWide, animated: false)
        onWideLayout(isWide)
    }

    func dispose() {
        onDispose()
    }
}
