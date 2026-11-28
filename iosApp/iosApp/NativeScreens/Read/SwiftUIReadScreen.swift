import Observation
import Shared
import SwiftUI
import UIKit

/// Keeps the reader's and its listening's ViewModels for the screen's lifetime, follows their state, and tells the
/// Compose entry around the screen what only SwiftUI knows: the bottom bar's height and the day completion banner to
/// draw over it.
@Observable
final class ReadScreenModel {
    private(set) var state: ReadUiState? = nil
    private(set) var listening: ReadListeningUiState? = nil
    /// Whether the shared root lays the app out wide, where the listen button moves to the navigation bar.
    private(set) var isWide = false
    /// Goes up by one on each `ShowSleepTimerEnded`, so the view shows its notice.
    private(set) var sleepTimerEndedCount = 0

    @ObservationIgnored private let host: NativeReadHost
    @ObservationIgnored private var holder: ViewModelHolder<ReadViewModel>?
    @ObservationIgnored private var listeningHolder: ViewModelHolder<ReadListeningViewModel>?
    @ObservationIgnored private var watches: [any Watch] = []
    @ObservationIgnored private var reportedBottomBarHeight: CGFloat?
    @ObservationIgnored private var reportedVisibleChapter: ReadChapterKey?

    init(route: ReadNavRoute, host: NativeReadHost) {
        self.host = host
        // Koin only fails here on a wiring bug; the screen then stays on its loading state instead of crashing.
        guard let holder = try? NativeViewModels.shared.createRead(route: route) else { return }
        self.holder = holder
        // The reader's ViewModel has no UiAction: it navigates through the shared back stack itself.
        watches = [
            holder.viewModel.stateWatcher.observe { [weak self] state in
                self?.receive(state)
            },
        ]
        guard let listeningHolder = try? NativeViewModels.shared.createReadListening(route: route) else { return }
        self.listeningHolder = listeningHolder
        watches += [
            listeningHolder.viewModel.actionWatcher.observe { [weak self] action in
                if action is ReadListeningUiActionShowSleepTimerEnded {
                    self?.sleepTimerEndedCount += 1
                }
            },
            listeningHolder.viewModel.stateWatcher.observe { [weak self] listening in
                self?.listening = listening
            },
        ]
    }

    func send(_ event: any ReadUiEvent) {
        holder?.viewModel.onEvent(event: event)
    }

    func sendListening(_ event: any ReadListeningUiEvent) {
        listeningHolder?.viewModel.onEvent(event: event)
    }

    func setWideLayout(_ isWide: Bool) {
        self.isWide = isWide
        send(ReadUiEventOnWidthClassChanged(isWide: isWide))
    }

    /// The bottom bar's height in points, home indicator included, or zero while vertical reading hides it.
    func reportBottomBarHeight(_ height: CGFloat) {
        guard height != reportedBottomBarHeight else { return }
        reportedBottomBarHeight = height
        host.onBottomBarHeightChange(heightPoints: Double(height))
    }

    /// The chapter at the top of the text, which vertical reading changes without leaving the screen.
    func reportVisibleChapter(_ chapter: ReadChapterKey) {
        guard chapter != reportedVisibleChapter else { return }
        reportedVisibleChapter = chapter
        send(ReadUiEventOnVisibleChapterChanged(bookId: chapter.bookId, chapterNumber: chapter.chapterNumber))
    }

    /// Ends the screen: stops watching and clears the ViewModels, which ends a verse selection made in its chapters
    /// and detaches the reader from the listening session.
    func clear() {
        watches.forEach { $0.cancel() }
        watches = []
        holder?.clear()
        holder = nil
        listeningHolder?.clear()
        listeningHolder = nil
    }

    private func receive(_ state: ReadUiState) {
        self.state = state
        host.onDayCompletionBannerChange(day: state.dayCompletionBanner)
    }
}

/// A chapter of the text, by book and number: vertical reading shows several chapters on one screen.
struct ReadChapterKey: Hashable {
    let bookId: BookId
    let chapterNumber: Int32

    init(bookId: BookId, chapterNumber: Int32) {
        self.bookId = bookId
        self.chapterNumber = chapterNumber
    }

    init(_ chapter: ReadChapterUiModel) {
        self.init(bookId: chapter.chapter.bookId, chapterNumber: chapter.chapter.chapterNumber)
    }

    static func == (lhs: ReadChapterKey, rhs: ReadChapterKey) -> Bool {
        lhs.bookId.name == rhs.bookId.name && lhs.chapterNumber == rhs.chapterNumber
    }

    func hash(into hasher: inout Hasher) {
        hasher.combine(bookId.name)
        hasher.combine(chapterNumber)
    }
}

/// Hosts the SwiftUI reader in place of the shared Read entry; Compose disposes it when the entry leaves the back stack.
final class SwiftUIReadScreen: NativeReadScreen {
    let viewController: UIViewController
    private let model: ReadScreenModel

    init(route: ReadNavRoute, host: NativeReadHost) {
        let model = ReadScreenModel(route: route, host: host)
        self.model = model
        let hostingController = UIHostingController(rootView: ReadView(model: model))
        // A SwiftUI NavigationStack inside the Compose interop view gets a zero leading layout margin,
        // which pins the title to the screen edge; a UIKit navigation controller does not.
        viewController = UINavigationController(rootViewController: hostingController)
    }

    func onWideLayoutChange(isWide: Bool) {
        model.setWideLayout(isWide)
    }

    func onDayCompletionBannerDismissed() {
        model.send(ReadUiEventOnDayCompletionBannerDismissed.shared)
    }

    func dispose() {
        model.clear()
    }
}
