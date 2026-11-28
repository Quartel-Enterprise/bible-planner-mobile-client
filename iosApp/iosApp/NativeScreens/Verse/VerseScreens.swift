import Shared
import UIKit

/// Builds the sheets and alerts around the verse selection panel, each with the model that keeps its ViewModel.
enum VerseScreens {
    static func selection(host: NativeVerseSelectionHost) -> any NativeVerseSelectionScreen {
        SwiftUIVerseSelectionScreen(host: host)
    }

    /// The shared UI draws this one as a dialog, so it is a system alert here.
    static func deleteHighlightColor(route: DeleteHighlightColorNavRoute) -> any NativeSheetScreen {
        let model = NativeScreenModel<DeleteHighlightColorViewModel, Never, any DeleteHighlightColorUiEvent>(
            { try NativeViewModels.shared.createDeleteHighlightColor(route: route) },
            deliver: { viewModel, event in viewModel.onEvent(event: event) }
        )
        let strings = VerseText(localization: NativeLocalization.current())
        model.followActions { viewModel in
            viewModel.actionWatcher.observe { action in
                guard let deletion = action as? DeleteHighlightColorUiActionNotifyDeletion else { return }
                // The alert closes right after, so the message goes to the root's snackbar, as in Compose.
                NativeSnackbar.shared.show(
                    text: strings.deletionMessage(hasKeptHighlights: deletion.hasKeptHighlights),
                    isDismissible: true
                )
            }
        }
        let alert = UIAlertController(
            title: strings.text("delete_highlight_color_title"),
            message: strings.text("delete_highlight_color_message"),
            preferredStyle: .alert
        )
        alert.addAction(UIAlertAction(title: strings.text("delete_color_keep_highlights"), style: .default) { _ in
            model.send(DeleteHighlightColorUiEventOnConfirmClick(shouldKeepHighlights: true))
        })
        alert.addAction(UIAlertAction(title: strings.text("delete_color_and_highlights"), style: .destructive) { _ in
            model.send(DeleteHighlightColorUiEventOnConfirmClick(shouldKeepHighlights: false))
        })
        alert.addAction(UIAlertAction(title: strings.text("cancel"), style: .cancel) { _ in
            model.send(DeleteHighlightColorUiEventOnCancelClick.shared)
        })
        // An alert can't be swiped away: it only closes through its buttons, which reach the ViewModel.
        return SwiftUISheetScreen(
            presenter: NativeSheetPresenter(viewController: alert, onUserDismiss: {}),
            onDispose: model.clear
        )
    }

    static func shareVerse(route: ShareVerseNavRoute) -> any NativeSheetScreen {
        let model = NativeScreenModel<ShareVerseViewModel, ShareVerseUiState, any ShareVerseUiEvent>(
            { try NativeViewModels.shared.createShareVerse(route: route) },
            deliver: { viewModel, event in viewModel.onEvent(event: event) }
        )
        model.followState { viewModel, onEach in viewModel.stateWatcher.observe(onEach: onEach) }
        model.followActions { viewModel in
            viewModel.actionWatcher.observe { action in
                // The image actions come from the composer, which stays in Compose with its own ViewModel.
                guard let shareText = action as? ShareVerseUiActionShareText else { return }
                // The watcher delivers on the main thread, where UIKit must be used.
                MainActor.assumeIsolated { presentShareSheet(text: shareText.content.shareText) }
            }
        }
        return SwiftUISheetScreen(
            rootView: ShareVerseView(model: model),
            style: .sheet(detents: [.medium()]),
            onUserDismiss: { model.send(ShareVerseUiEventOnDismiss.shared) },
            onDispose: model.clear
        )
    }

    /// The system share sheet over the topmost controller, which is the share sheet itself.
    @MainActor
    private static func presentShareSheet(text: String) {
        guard let presenter = topViewController() else { return }
        let activityController = UIActivityViewController(activityItems: [text], applicationActivities: nil)
        // On iPad the share sheet is a popover, and UIKit raises an exception when it has no anchor.
        if let popover = activityController.popoverPresentationController {
            popover.sourceView = presenter.view
            popover.sourceRect = CGRect(x: presenter.view.bounds.midX, y: presenter.view.bounds.midY, width: 0, height: 0)
            popover.permittedArrowDirections = []
        }
        presenter.present(activityController, animated: true)
    }
}
