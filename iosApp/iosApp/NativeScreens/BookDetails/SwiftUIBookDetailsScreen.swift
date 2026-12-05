import Observation
import Shared
import SwiftUI

/// Keeps the book details ViewModel for the screen's lifetime and follows its state.
@Observable
final class BookDetailsScreenModel {
    private(set) var state: (any BookDetailsUiState)? = nil
    /// Whether the root shows the book beside the Books list, where it closes instead of going back.
    var isBesideList = false

    @ObservationIgnored private let connection: ViewModelConnection<BookDetailsViewModel>

    init(route: BookDetailsNavRoute) {
        connection = ViewModelConnection { try NativeViewModels.shared.createBookDetails(route: route) }
        // The ViewModel has no UiAction: it navigates through the shared back stack itself.
        connection.watch { viewModel in
            [viewModel.stateWatcher.observe { [weak self] state in self?.state = state }]
        }
    }

    func send(_ event: any BookDetailsUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    func clear() {
        connection.clear()
    }
}

/// Hosts the SwiftUI book details in place of the shared entry; Compose disposes it when the entry leaves the back
/// stack.
final class SwiftUIBookDetailsScreen: NativeScreen, BesideListScreen {
    let viewController: PlatformViewController
    let listItemId: String
    private let model: BookDetailsScreenModel

    init(route: BookDetailsNavRoute) {
        listItemId = route.bookId
        let model = BookDetailsScreenModel(route: route)
        self.model = model
        viewController = makePageController(rootView: BookDetailsView(model: model))
    }

    func setBesideList(_ isBeside: Bool) {
        guard model.isBesideList != isBeside else { return }
        model.isBesideList = isBeside
        #if os(macOS)
        // Beside the list the window's title and toolbar stay the list's, as a study beside its reader leaves them.
        (viewController as? NSHostingController<AnyView>)?.sceneBridgingOptions = isBeside ? [] : [.title, .toolbars]
        #endif
    }

    func dispose() {
        model.clear()
    }
}
