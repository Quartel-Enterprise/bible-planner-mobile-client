import Observation
import Shared
import SwiftUI
import UIKit

/// Keeps the paywall's ViewModel for the screen's lifetime and follows its state and actions.
@Observable
final class PaywallScreenModel {
    private(set) var state: (any PaywallUiState)? = nil
    /// The last error, kept after the alert closes so its title doesn't go empty while it fades out.
    private(set) var error: PaywallErrorAlert? = nil
    /// Whether the error alert shows; the alert's own dismissal sets it back to false.
    var isErrorShown = false

    @ObservationIgnored private let connection: ViewModelConnection<PaywallViewModel>

    init(route: PaywallNavRoute) {
        connection = ViewModelConnection { try NativeViewModels.shared.createPaywall(route: route) }
        connection.watch { viewModel in
            [
                viewModel.stateWatcher.observe { [weak self] state in self?.state = state },
                viewModel.actionWatcher.observe { [weak self] action in self?.handle(action) },
            ]
        }
    }

    func send(_ event: any PaywallUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    /// Ends the screen: stops watching and clears the ViewModel, which cancels a purchase still loading its plans.
    func clear() {
        connection.clear()
    }

    private func handle(_ action: any PaywallUiAction) {
        guard let showError = action as? PaywallUiActionShowError else { return }
        let kind = PaywallErrorKind(showError.error)
        // The user closed the store's own purchase sheet: that is a choice, not an error to alert about.
        guard kind != .purchaseCancelled else { return }
        error = PaywallErrorAlert(kind: kind, storeName: showError.storeName)
        isErrorShown = true
    }
}

/// Hosts the SwiftUI paywall in place of the shared Paywall entry; Compose disposes it when the entry leaves the
/// back stack.
final class SwiftUIPaywallScreen: NativeScreen {
    let viewController: UIViewController
    private let model: PaywallScreenModel

    init(route: PaywallNavRoute) {
        let model = PaywallScreenModel(route: route)
        self.model = model
        let hostingController = UIHostingController(rootView: PaywallView(model: model))
        // A SwiftUI NavigationStack inside the Compose interop view gets a zero leading layout margin,
        // which pins the toolbar to the screen edge; a UIKit navigation controller does not.
        viewController = UINavigationController(rootViewController: hostingController)
    }

    func dispose() {
        model.clear()
    }
}
