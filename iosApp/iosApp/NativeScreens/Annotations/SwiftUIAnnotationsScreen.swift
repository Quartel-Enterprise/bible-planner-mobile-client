import Observation
import Shared
import SwiftUI
import UIKit

/// Keeps the annotations ViewModel for the screen's lifetime, follows its state and actions, and owns the search text.
@Observable
final class AnnotationsScreenModel {
    private(set) var state: AnnotationsUiState? = nil
    /// What the search field shows; see `syncSearchQuery`.
    private(set) var searchText = ""

    @ObservationIgnored private let connection = ViewModelConnection<AnnotationsViewModel> {
        try NativeViewModels.shared.createAnnotations()
    }

    /// Queries sent to the ViewModel, so a state that arrives late never overwrites newer keystrokes.
    @ObservationIgnored private var queryEchoes = PendingEchoes()

    init() {
        connection.watch { viewModel in
            [
                viewModel.stateWatcher.observe { [weak self] state in self?.receive(state) },
                viewModel.actionWatcher.observe { action in AnnotationsScreenModel.handle(action) },
            ]
        }
    }

    var content: AnnotationsContentUiModel? {
        state.flatMap { NativeLoadable.shared.valueOrNull(loadable: $0.content) as? AnnotationsContentUiModel }
    }

    func send(_ event: AnnotationsUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    func editSearch(_ query: String) {
        guard query != searchText else { return }
        searchText = query
        queryEchoes.append(query)
        send(AnnotationsUiEventOnSearchQueryChange(query: query))
    }

    func clear() {
        connection.clear()
    }

    private func receive(_ state: AnnotationsUiState) {
        self.state = state
        syncSearchQuery(state.searchQuery)
    }

    /// The field keeps what the user types: queries the ViewModel echoes back are skipped, and any other value (cleared
    /// with the filters or by closing the search) replaces the field's text.
    private func syncSearchQuery(_ stateQuery: String) {
        if let replacement = queryEchoes.replacement(for: stateQuery, fieldText: searchText) {
            searchText = replacement
        }
    }

    /// The screen stays open under the root's snackbar, which the Compose root draws over it.
    private static func handle(_ action: any AnnotationsUiAction) {
        guard action is AnnotationsUiActionNotifyAnnotationRemoved else { return }
        let strings = AnnotationsText(localization: NativeLocalization.current(), bookNames: [:])
        NativeSnackbar.shared.show(text: strings.text("annotation_removed"), isDismissible: true)
    }
}

/// Hosts the SwiftUI annotations in place of the shared Annotations entry; Compose disposes it when the entry leaves
/// the back stack.
final class SwiftUIAnnotationsScreen: NativeScreen {
    let viewController: UIViewController
    private let model: AnnotationsScreenModel

    init() {
        let model = AnnotationsScreenModel()
        self.model = model
        let hostingController = UIHostingController(rootView: AnnotationsView(model: model))
        // A SwiftUI NavigationStack inside the Compose interop view gets a zero leading layout margin,
        // which pins the title to the screen edge; a UIKit navigation controller does not.
        viewController = UINavigationController(rootViewController: hostingController)
    }

    func dispose() {
        model.clear()
    }
}
