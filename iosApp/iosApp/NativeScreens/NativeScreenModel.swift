import Observation
import Shared

/// Keeps a screen's ViewModel for the screen's lifetime, mirrors its state for SwiftUI and sends it the screen's
/// events, so a screen whose ViewModel has nothing more than a state, actions and events needs no model of its own.
@Observable
final class NativeScreenModel<ViewModel: AnyObject, State, Event> {
    private(set) var state: State?

    @ObservationIgnored private let connection: ViewModelConnection<ViewModel>
    @ObservationIgnored private let deliver: (ViewModel, Event) -> Void

    /// `deliver` hands an event to the ViewModel, since Swift doesn't see the shared ViewModels' common base class.
    init(_ createHolder: () throws -> ViewModelHolder<ViewModel>, deliver: @escaping (ViewModel, Event) -> Void) {
        connection = ViewModelConnection(createHolder)
        self.deliver = deliver
    }

    /// Mirrors the ViewModel's state into `state`; `observe` starts the watch on its `stateWatcher`.
    func followState(_ observe: @escaping (ViewModel, @escaping (State) -> Void) -> any Watch) {
        connection.watch { viewModel in
            [observe(viewModel) { [weak self] state in self?.state = state }]
        }
    }

    /// Runs `observe`'s watch on the ViewModel's one-off actions until the screen goes away.
    func followActions(_ observe: @escaping (ViewModel) -> any Watch) {
        connection.watch { viewModel in [observe(viewModel)] }
    }

    var hasViewModel: Bool {
        connection.hasViewModel
    }

    func send(_ event: Event) {
        guard let viewModel = connection.viewModel else { return }
        deliver(viewModel, event)
    }

    func clear() {
        connection.clear()
    }
}

/// Closes a screen once, however many ways it asks to: a button, a swipe down, or a state with nothing to show.
final class CloseOnce {
    private var close: (() -> Void)?

    init(_ close: @escaping () -> Void) {
        self.close = close
    }

    func callAsFunction() {
        let pending = close
        close = nil
        pending?()
    }
}
