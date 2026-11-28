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
