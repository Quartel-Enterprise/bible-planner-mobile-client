import Shared

/// Keeps a screen's ViewModel through its `ViewModelHolder` with the watches on its flows, and ends both together.
final class ViewModelConnection<ViewModel: AnyObject> {
    private var holder: ViewModelHolder<ViewModel>?
    private var watches: [any Watch] = []

    /// Koin only fails here on a wiring bug; the screen then stays on its loading state instead of crashing.
    init(_ createHolder: () throws -> ViewModelHolder<ViewModel>) {
        holder = try? createHolder()
    }

    var viewModel: ViewModel? {
        holder?.viewModel
    }

    var hasViewModel: Bool {
        holder != nil
    }

    func watch(_ startWatches: (ViewModel) -> [any Watch]) {
        guard let viewModel else { return }
        watches += startWatches(viewModel)
    }

    /// Ends the screen: stops watching and clears the ViewModel, which cancels its work.
    func clear() {
        watches.forEach { $0.cancel() }
        watches = []
        holder?.clear()
        holder = nil
    }
}

/// A sheet's swipe down: the ViewModel's dismissal while the screen has a ViewModel, or nil without one, so the sheet
/// pops its own route instead of leaving it on the back stack.
func viewModelDismissal(hasViewModel: Bool, _ dismiss: @escaping () -> Void) -> (() -> Void)? {
    hasViewModel ? dismiss : nil
}
