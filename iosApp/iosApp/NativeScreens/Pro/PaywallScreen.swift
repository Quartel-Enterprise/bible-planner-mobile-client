import Observation
import Shared
import SwiftUI

/// Keeps the paywall's ViewModel for the screen's lifetime and follows its state and actions.
@Observable
final class PaywallScreenModel {
    private(set) var state: (any PaywallUiState)? = nil
    /// The last error, kept after the alert closes so its title doesn't go empty while it fades out.
    private(set) var error: PaywallErrorAlert? = nil
    /// Whether the error alert shows; the alert's own dismissal sets it back to false.
    var isErrorShown = false

    @ObservationIgnored private let route: PaywallNavRoute
    @ObservationIgnored private var connection: ViewModelConnection<PaywallViewModel>

    init(route: PaywallNavRoute) {
        self.route = route
        connection = PaywallScreenModel.connect(route: route)
        watch()
    }

    /// Asks the store for the plans again after they failed to load. The ViewModel loads them once, as it is built,
    /// and has no event to load them again, so the screen takes a new one.
    func retry() {
        guard state is PaywallUiStateError else { return }
        connection.clear()
        state = nil
        connection = PaywallScreenModel.connect(route: route)
        watch()
    }

    private static func connect(route: PaywallNavRoute) -> ViewModelConnection<PaywallViewModel> {
        ViewModelConnection { try NativeViewModels.shared.createPaywall(route: route) }
    }

    private func watch() {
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
    let viewController: PlatformViewController
    private let model: PaywallScreenModel

    init(route: PaywallNavRoute) {
        let model = PaywallScreenModel(route: route)
        self.model = model
        viewController = makePageController(rootView: PaywallView(model: model))
    }

    func dispose() {
        model.clear()
    }
}
