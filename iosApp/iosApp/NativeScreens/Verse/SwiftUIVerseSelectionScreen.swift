import Observation
import Shared
import SwiftUI

/// Keeps the selection panel's ViewModel for the panel's lifetime, follows its state, acts on its copy actions, and
/// tells the Compose entry around the panel how tall it is on narrow screens.
@Observable
final class VerseSelectionScreenModel {
    private(set) var state: VerseSelectionUiState? = nil
    /// Whether the shared root lays the app out wide, where the panel sits beside the reader instead of over it.
    private(set) var isWide = false

    @ObservationIgnored private let host: NativeVerseSelectionHost
    @ObservationIgnored private let connection: ViewModelConnection<VerseSelectionViewModel>
    @ObservationIgnored private var reportedHeight: CGFloat?

    init(host: NativeVerseSelectionHost) {
        self.host = host
        connection = ViewModelConnection { try NativeViewModels.shared.createVerseSelection() }
        connection.watch { viewModel in
            [
                viewModel.stateWatcher.observe { [weak self] state in
                    self?.state = state
                },
                viewModel.actionWatcher.observe { action in
                    // The watcher delivers on the main thread, where UIKit must be used.
                    MainActor.assumeIsolated { VerseSelectionScreenModel.perform(action) }
                },
            ]
        }
    }

    func send(_ event: any VerseSelectionUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    func setWideLayout(_ isWide: Bool) {
        self.isWide = isWide
    }

    /// The panel's height in points, home indicator included, which Compose gives its view on narrow screens.
    func reportPanelHeight(_ height: CGFloat) {
        guard height != reportedHeight else { return }
        reportedHeight = height
        host.onPanelHeightChange(heightPoints: Double(height))
    }

    /// Ends the panel: stops watching and clears the ViewModel, which ends the selection.
    func clear() {
        connection.clear()
    }

    @MainActor
    private static func perform(_ action: any VerseSelectionUiAction) {
        if let copy = action as? VerseSelectionUiActionCopyToClipboard {
            PlatformActions.copy(copy.text)
        } else if action is VerseSelectionUiActionNotifyCopied {
            // The root's snackbar, as the Compose panel shows it.
            let strings = VerseText(localization: NativeLocalization.current())
            NativeSnackbar.shared.show(text: strings.text("copied_to_clipboard"), isDismissible: true)
        }
    }
}

/// Hosts the SwiftUI selection panel in place of the shared one; Compose disposes it when the panel's route is gone.
final class SwiftUIVerseSelectionScreen: NativeVerseSelectionScreen {
    let viewController: PlatformViewController
    private let model: VerseSelectionScreenModel

    init(host: NativeVerseSelectionHost) {
        let model = VerseSelectionScreenModel(host: host)
        self.model = model
        let hostingController = PlatformHostingController(rootView: VerseSelectionView(model: model))
        // The reader shows around the panel's rounded top on narrow screens; an AppKit hosting view is clear already.
        #if os(iOS)
        hostingController.view.backgroundColor = .clear
        #endif
        viewController = hostingController
    }

    func onWideLayoutChange(isWide: Bool) {
        model.setWideLayout(isWide)
    }

    func dispose() {
        model.clear()
    }
}
