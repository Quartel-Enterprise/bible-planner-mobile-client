import Shared
import SwiftUI
#if os(iOS)
import UIKit
#endif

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
        #if os(iOS)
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
            presenter: NativeSheetPresenter(viewController: alert),
            onDispose: model.clear
        )
        #else
        return SwiftUISheetScreen(
            rootView: NativeAlertView(
                title: strings.text("delete_highlight_color_title"),
                message: strings.text("delete_highlight_color_message"),
                buttons: [
                    NativeAlertButton(title: strings.text("delete_color_keep_highlights")) {
                        model.send(DeleteHighlightColorUiEventOnConfirmClick(shouldKeepHighlights: true))
                    },
                    NativeAlertButton(title: strings.text("delete_color_and_highlights"), role: .destructive) {
                        model.send(DeleteHighlightColorUiEventOnConfirmClick(shouldKeepHighlights: false))
                    },
                    NativeAlertButton(title: strings.text("cancel"), role: .cancel) {
                        model.send(DeleteHighlightColorUiEventOnCancelClick.shared)
                    },
                ]
            ),
            style: .dialog,
            onDispose: model.clear
        )
        #endif
    }

    static func shareVerse(route: ShareVerseNavRoute) -> any NativeSheetScreen {
        let model = NativeScreenModel<ShareVerseViewModel, ShareVerseUiState, any ShareVerseUiEvent>(
            { try NativeViewModels.shared.createShareVerse(route: route) },
            deliver: { viewModel, event in
                // A second tap while the composer slides in would push a second composer.
                if event is ShareVerseUiEventOnShareAsImageClick {
                    guard ShareImageComposerGate.open() else { return }
                }
                viewModel.onEvent(event: event)
            }
        )
        model.followState { viewModel, onEach in viewModel.stateWatcher.observe(onEach: onEach) }
        model.followActions { viewModel in
            viewModel.actionWatcher.observe { action in
                // The image actions come from the composer, which has its own ViewModel and screen model.
                guard let shareText = action as? ShareVerseUiActionShareText else { return }
                // The shared share sheet the Compose version opens, over the topmost controller (this sheet).
                PlatformActions.share(message: shareText.content.shareText, imageBytes: nil)
            }
        }
        return SwiftUISheetScreen(
            rootView: ShareVerseView(model: model),
            style: .sheet(detents: [.medium()]),
            onUserDismiss: viewModelDismissal(hasViewModel: model.hasViewModel) {
                model.send(ShareVerseUiEventOnDismiss.shared)
            },
            onDispose: model.clear
        )
    }

    /// The image composer, stacked on the first step's sheet; a swipe down closes it like its close button.
    static func shareVerseImage(route: ShareVerseImageNavRoute) -> any NativeSheetScreen {
        let model = ShareVerseImageScreenModel(route: route)
        // Once only: a second close would pop the first step's sheet below too.
        let close = CloseOnce { model.send(ShareVerseUiEventOnDismiss.shared) }
        return SwiftUISheetScreen(
            rootView: ShareVerseImageView(model: model, onClose: { close() }),
            style: .sheet(detents: [.large()]),
            onUserDismiss: viewModelDismissal(hasViewModel: model.hasViewModel) { close() },
            onDispose: {
                model.clear()
                ShareImageComposerGate.close()
            }
        )
    }
}

/// Lets the share sheet open the image composer once until that composer's route is gone.
enum ShareImageComposerGate {
    private static var isOpen = false

    /// Whether the composer may open now; it then counts as open.
    static func open() -> Bool {
        guard !isOpen else { return false }
        isOpen = true
        return true
    }

    static func close() {
        isOpen = false
    }
}
