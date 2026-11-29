import Observation
import Shared

/// Keeps the day study card's ViewModel while the day shows the card, starts it for the day's passages, and hands the
/// day what the card asks for: the study route, the paywall, the login warning or a notice.
@Observable
final class DayStudyCardModel {
    private(set) var state: DayStudyUiState? = nil

    /// Sends the day's ViewModel the events the shared Day screen sends for the card.
    @ObservationIgnored var onDayEvent: (DayUiEvent) -> Void = { _ in }
    @ObservationIgnored private var connection: ViewModelConnection<DayStudyViewModel>?
    @ObservationIgnored private var startedPassages: [PassageModel] = []
    @ObservationIgnored private var startedRoute: DayNavRoute?
    @ObservationIgnored private var startTask: Task<Void, Never>?

    /// The card, which the shared state keeps in a `Loadable` the framework doesn't export; nil while it loads.
    var card: DayStudyCardUiModel? {
        state.flatMap { NativeLoadable.shared.valueOrNull(loadable: $0.card) as? DayStudyCardUiModel }
    }

    /// Builds the ViewModel the first time the card shows, as the shared Day screen does only on narrow screens, and
    /// starts it again whenever the day's passages change, as the shared card's effect does.
    func start(passages: [PassageModel], route: DayNavRoute) {
        if connection == nil {
            connect()
        }
        guard passages != startedPassages || route != startedRoute else { return }
        startedPassages = passages
        startedRoute = route
        startTask?.cancel()
        startTask = Task { @MainActor [weak self] in
            // The label the study is generated with ("Genesis 1-3, Mark 1"), from the shared Compose resources.
            let label = try? await NativeBookNames.shared.loadReadingLabel(passages: passages)
            guard !Task.isCancelled, let self else { return }
            guard let label, !label.isEmpty else {
                // A study is never generated without its label: the card keeps loading, and the next day state
                // tries again.
                startedPassages = []
                startedRoute = nil
                return
            }
            connection?.viewModel?.onEvent(
                event: DayStudyUiEventOnStart(passages: passages, dayRoute: route, label: label)
            )
        }
    }

    func onCardClick() {
        connection?.viewModel?.onEvent(event: DayStudyUiEventOnCardClick.shared)
    }

    /// Ends the card with the day: stops watching and clears the ViewModel, which lets its day go from the active one.
    func clear() {
        startTask?.cancel()
        startTask = nil
        connection?.clear()
        connection = nil
    }

    private func connect() {
        let connection = ViewModelConnection { try NativeViewModels.shared.createDayStudyCard() }
        connection.watch { viewModel in
            [
                viewModel.stateWatcher.observe { [weak self] state in self?.state = state },
                viewModel.actionWatcher.observe { [weak self] action in self?.handle(action) },
            ]
        }
        self.connection = connection
    }

    private func handle(_ action: any DayStudyUiAction) {
        if action is DayStudyUiActionNavigateToStudy {
            onDayEvent(DayUiEventOnDayStudyNavigate.shared)
        } else if action is DayStudyUiActionNavigateToPaywall {
            onDayEvent(DayUiEventOnDayStudySubscribeClick.shared)
        } else if action is DayStudyUiActionNavigateToLoginWarning {
            onDayEvent(DayUiEventOnDayStudyLoginRequired.shared)
        } else if action is DayStudyUiActionShowOffline {
            onDayEvent(DayUiEventOnDayStudyMessage(message: Self.strings.text("day_offline_message")))
        } else if let wait = action as? DayStudyUiActionShowWaitForGenerations {
            onDayEvent(DayUiEventOnDayStudyMessage(message: Self.strings.waitForGenerations(count: wait.count)))
        }
    }

    /// Read when a notice arrives, so it follows the in-app language.
    private static var strings: StudyText {
        StudyText(localization: NativeLocalization.current(), bookNames: [:])
    }
}
