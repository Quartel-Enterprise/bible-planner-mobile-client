import Observation
import Shared
import SwiftUI
#if os(iOS)
import UIKit
#endif

/// The chapter study's ViewModel needs nothing beyond its state and events; the host sends its width.
typealias ChapterStudyScreenModel =
    NativeScreenModel<ChapterStudyViewModel, ChapterStudyUiState, any ChapterStudyUiEvent>

/// Builds the chapter study and the day study, each with the model that keeps its ViewModel.
enum StudyScreens {
    static func chapterStudy(route: ChapterStudyNavRoute, isWide: Bool) -> any NativeWideLayoutScreen {
        let model = ChapterStudyScreenModel(
            { try NativeViewModels.shared.createChapterStudy(route: route) },
            deliver: { viewModel, event in viewModel.onEvent(event: event) }
        )
        model.followState { viewModel, onEach in viewModel.stateWatcher.observe(onEach: onEach) }
        // Beside a wide reader the study shares its pane with the listening player.
        let pane = StudyPaneWidth(isWide: isWide)
        return SwiftUIStudyScreen(
            rootView: ReaderSidePanelView(pane: pane, isCompanion: route.isCompanion) { ChapterStudyView(model: model, pane: pane) },
            isWide: isWide,
            onWideLayoutChange: { isWide in
                pane.isWide = isWide
                model.send(ChapterStudyUiEventOnWidthClassChanged(isWide: isWide))
            },
            onDispose: model.clear
        )
    }

    static func dayStudy(route: DayStudyNavRoute, isWide: Bool) -> any NativeWideLayoutScreen {
        let model = DayStudyScreenModel(route: route, isWide: isWide)
        return SwiftUIStudyScreen(
            rootView: DayStudyView(model: model),
            isWide: isWide,
            onWideLayoutChange: model.setWideLayout,
            onDispose: model.clear
        )
    }
}

/// Whether the chapter study sits beside the reader, where it drops its bar for a header of its own. The shared state
/// doesn't carry it, so the screen keeps it here.
@Observable
final class StudyPaneWidth {
    var isWide: Bool

    init(isWide: Bool) {
        self.isWide = isWide
    }
}

/// Hosts a SwiftUI study in place of its shared entry; Compose disposes it when the entry leaves the back stack.
final class SwiftUIStudyScreen: NativeWideLayoutScreen {
    let viewController: PlatformViewController
    private let onWideLayout: (Bool) -> Void
    private let onDispose: () -> Void

    /// `isWide` is the root's width as the screen is built, so a study beside the other pane never shows its bar.
    init(
        rootView: some View,
        isWide: Bool,
        onWideLayoutChange: @escaping (Bool) -> Void,
        onDispose: @escaping () -> Void
    ) {
        viewController = makePageController(rootView: rootView)
        Self.setBarHidden(isWide, of: viewController)
        onWideLayout = onWideLayoutChange
        self.onDispose = onDispose
    }

    /// Beside the reader or the day, what the study explains is already in sight and back leaves both panes, so the
    /// bar goes away.
    func onWideLayoutChange(isWide: Bool) {
        Self.setBarHidden(isWide, of: viewController)
        onWideLayout(isWide)
    }

    /// On the Mac the pane beside the reader or the day leaves the window's bar to that screen.
    private static func setBarHidden(_ isHidden: Bool, of controller: PlatformViewController) {
        #if os(iOS)
        (controller as? UINavigationController)?.setNavigationBarHidden(isHidden, animated: false)
        #else
        (controller as? NSHostingController<AnyView>)?.sceneBridgingOptions =
            isHidden ? [] : [.title, .toolbars]
        #endif
    }

    func dispose() {
        onDispose()
    }
}
