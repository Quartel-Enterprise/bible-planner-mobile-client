import Observation
import Shared
import SwiftUI
import UIKit

/// Keeps the book details ViewModel for the screen's lifetime and follows its state.
@Observable
final class BookDetailsScreenModel {
    private(set) var state: (any BookDetailsUiState)? = nil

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
final class SwiftUIBookDetailsScreen: NativeScreen {
    let viewController: UIViewController
    private let model: BookDetailsScreenModel

    init(route: BookDetailsNavRoute) {
        let model = BookDetailsScreenModel(route: route)
        self.model = model
        let hostingController = UIHostingController(rootView: BookDetailsView(model: model))
        // A SwiftUI NavigationStack inside the Compose interop view gets a zero leading layout margin,
        // which pins the title to the screen edge; a UIKit navigation controller does not.
        viewController = UINavigationController(rootViewController: hostingController)
    }

    func dispose() {
        model.clear()
    }
}
