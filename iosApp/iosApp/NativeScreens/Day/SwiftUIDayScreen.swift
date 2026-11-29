import Observation
import Shared
import SwiftUI
import UIKit

/// A snackbar of the shared screen, shown as an alert.
enum DayAlert: Equatable {
    case message(DayMessageKind)
    case text(String)
}

/// Keeps the day's ViewModel for the screen's lifetime, follows its state and actions, and owns the notes text.
@Observable
final class DayScreenModel {
    private(set) var state: (any DayUiState)? = nil
    /// What the notes field shows; see `syncNotes`.
    private(set) var notes = ""
    private(set) var isWide = false
    /// Bumped by `DayUiAction.ClearFocus`, so the notes field gives up its focus.
    private(set) var focusClearCount = 0
    var alert: DayAlert? = nil
    /// The day study card, which the day shows on narrow screens only.
    let studyCard = DayStudyCardModel()

    @ObservationIgnored private var holder: ViewModelHolder<DayViewModel>?
    @ObservationIgnored private var watches: [any Watch] = []
    /// Notes sent to the ViewModel, so a state that arrives late never overwrites newer keystrokes.
    @ObservationIgnored private var noteEchoes = PendingEchoes()

    init(route: DayNavRoute, isWide: Bool) {
        self.isWide = isWide
        // Koin only fails here on a wiring bug; the screen then stays on its loading state instead of crashing.
        guard let holder = try? NativeViewModels.shared.createDay(route: route) else { return }
        self.holder = holder
        let viewModel = holder.viewModel
        studyCard.onDayEvent = { [weak self] event in
            self?.send(event)
        }
        watches = [
            viewModel.actionWatcher.observe { [weak self] action in
                self?.handle(action)
            },
            viewModel.stateWatcher.observe { [weak self] state in
                self?.receive(state)
            },
        ]
    }

    func send(_ event: DayUiEvent) {
        holder?.viewModel.onEvent(event: event)
    }

    func editNotes(_ text: String) {
        guard text != notes else { return }
        notes = text
        noteEchoes.append(text)
        send(DayUiEventOnNotesChanged(notes: text))
    }

    func setWideLayout(_ isWide: Bool) {
        self.isWide = isWide
        send(DayUiEventOnWidthClassChanged(isWide: isWide))
        startStudyCardIfShown()
    }

    /// Ends the screen: stops watching and clears the ViewModel, which saves notes still waiting for their debounce.
    func clear() {
        watches.forEach { $0.cancel() }
        watches = []
        studyCard.clear()
        holder?.clear()
        holder = nil
    }

    private func receive(_ state: any DayUiState) {
        self.state = state
        if let loaded = state as? DayUiStateLoaded {
            syncNotes(loaded.day.notes ?? "")
        }
        startStudyCardIfShown()
    }

    /// On wide screens the study opens in the panel beside the day instead, so the card and its ViewModel wait for a
    /// narrow layout, as the shared Day screen composes the card only there.
    private func startStudyCardIfShown() {
        guard !isWide, let loaded = state as? DayUiStateLoaded else { return }
        studyCard.start(passages: loaded.day.passages, route: loaded.dayRoute)
    }

    /// The field keeps what the user types: notes the ViewModel echoes back are skipped, and any other value (deleted
    /// from the dialog, or removed by the free notes limit) replaces the field's text.
    private func syncNotes(_ stateNotes: String) {
        if let replacement = noteEchoes.replacement(for: stateNotes, fieldText: notes) {
            notes = replacement
        }
    }

    private func handle(_ action: any DayUiAction) {
        if let snackBar = action as? DayUiActionShowSnackBar {
            alert = .message(DayMessageKind(snackBar.message))
        } else if let snackBar = action as? DayUiActionShowSnackBarText {
            alert = .text(snackBar.message)
        } else if action is DayUiActionClearFocus {
            focusClearCount += 1
        }
    }
}

/// Hosts the SwiftUI day in place of the shared Day entry; Compose disposes it when the entry leaves the back stack.
final class SwiftUIDayScreen: NativeWideLayoutScreen {
    let viewController: UIViewController
    private let model: DayScreenModel

    /// `isWide` is the root's width as the screen is built, so a wide day never shows the card for a frame.
    init(route: DayNavRoute, isWide: Bool) {
        let model = DayScreenModel(route: route, isWide: isWide)
        self.model = model
        let hostingController = UIHostingController(rootView: DayView(model: model))
        // A SwiftUI NavigationStack inside the Compose interop view gets a zero leading layout margin,
        // which pins the title to the screen edge; a UIKit navigation controller does not.
        viewController = UINavigationController(rootViewController: hostingController)
    }

    func onWideLayoutChange(isWide: Bool) {
        model.setWideLayout(isWide)
    }

    func dispose() {
        model.clear()
    }
}
