import Observation
import Shared
import SwiftUI
import UIKit

/// Keeps the reader appearance ViewModel for the sheet's lifetime and follows its state.
@Observable
final class ReaderAppearanceScreenModel {
    private(set) var state: ReaderAppearanceUiState? = nil
    /// Whether the shared root lays the app out wide, where the focused verse option shows.
    private(set) var isWide = false

    @ObservationIgnored private let connection = ViewModelConnection<ReaderAppearanceViewModel> {
        try NativeViewModels.shared.createReaderAppearance()
    }

    init() {
        connection.watch { viewModel in
            [viewModel.stateWatcher.observe { [weak self] state in self?.state = state }]
        }
    }

    func send(_ event: any ReaderAppearanceUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    func setWideLayout(_ isWide: Bool) {
        self.isWide = isWide
    }

    var hasViewModel: Bool {
        connection.hasViewModel
    }

    func clear() {
        connection.clear()
    }
}

/// The reader appearance sheet; Kotlin hands it the shared root's width, which a UIKit sheet can't measure.
final class SwiftUIReaderAppearanceScreen: NativeReaderAppearanceScreen {
    private let model: ReaderAppearanceScreenModel
    private let sheet: SwiftUISheetScreen

    var viewController: UIViewController {
        sheet.viewController
    }

    init() {
        let model = ReaderAppearanceScreenModel()
        self.model = model
        sheet = SwiftUISheetScreen(
            rootView: ReaderAppearanceView(model: model),
            onUserDismiss: viewModelDismissal(hasViewModel: model.hasViewModel) {
                model.send(ReaderAppearanceUiEventOnDismiss.shared)
            },
            onDispose: model.clear
        )
    }

    func onWideLayoutChange(isWide: Bool) {
        model.setWideLayout(isWide)
    }

    func present(host: UIViewController, popRoute: @escaping () -> Void) {
        sheet.present(host: host, popRoute: popRoute)
    }

    func dismissSheet() {
        sheet.dismissSheet()
    }

    func dispose() {
        sheet.dispose()
    }
}
