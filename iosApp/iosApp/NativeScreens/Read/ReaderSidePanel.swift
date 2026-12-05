import Observation
import Shared
import SwiftUI

/// The link between a wide reader and the pane beside it, which are separate screens: the pane shows the chapter's
/// study or the listening player, as the reader's listening ViewModel says (it remembers the choice and turns the
/// pane when listening starts), and the reader learns from here whether a pane is there to turn.
@Observable
final class ReaderPaneCoordinator {
    static let shared = ReaderPaneCoordinator()

    enum Tab: String, CaseIterable {
        case study = "STUDY"
        case listen = "LISTEN"

        init?(_ panel: ReaderSidePanel?) {
            guard let panel else { return nil }
            self.init(rawValue: panel.name)
        }

        var panel: ReaderSidePanel {
            switch self {
            case .study: .study
            case .listen: .listen
            }
        }
    }

    /// What the pane shows, from the reader beside it; nil until a reader has read the remembered choice. A new
    /// reader (listening moved to the next chapter) keeps the last side until its own ViewModel says.
    var tab: Tab?
    /// Whether remote config offers listening: without it the pane is the study alone, with no selector.
    var isListeningOffered = false
    /// How many panes show the selector; none on narrow windows, where listening opens the player's sheet instead.
    private var shownCount = 0
    /// The reader beside the pane: the one on screen, which takes the selector's choice and the listen button.
    @ObservationIgnored weak var reader: ReadScreenModel?

    private init() {}

    var isShown: Bool {
        shownCount > 0
    }

    func paneAppeared() {
        shownCount += 1
    }

    func paneDisappeared() {
        shownCount = max(shownCount - 1, 0)
    }

    /// Turns the pane at once, so the selector doesn't snap back while the ViewModel's state comes round to say so.
    func select(_ tab: Tab) {
        guard let reader else { return }
        self.tab = tab
        reader.sendListening(ReadListeningUiEventOnSidePanelSelect(panel: tab.panel))
    }

    /// Starts listening to the chapter at the top of the reader beside the pane.
    func listen() {
        guard let reader, let chapter = reader.visibleChapter else { return }
        reader.listen(to: chapter, source: .sidePanel)
    }
}

/// The chapter study, and beside a wide reader the selector that turns the pane to the listening player. The study
/// keeps one place in the view whatever the width, so a rotation doesn't rebuild it.
struct ReaderSidePanelView<Study: View>: View {
    let pane: StudyPaneWidth
    /// The study the reader keeps beside itself. A study the person opened shows as it is, with no selector, also
    /// once a widened window puts it beside the reader.
    let isCompanion: Bool
    @ViewBuilder let study: Study

    @State private var localization = NativeLocalization.current()
    @State private var isCounted = false

    var body: some View {
        let panel = ReaderPaneCoordinator.shared
        let strings = ReadText(localization: localization, bookNames: [:])
        // The selector shows beside the reader while listening is offered and the remembered choice is known.
        let sharesPane = isCompanion && pane.isWide && panel.isListeningOffered
        let tab = sharesPane ? panel.tab : nil
        // Neither side until the reader knows the remembered choice, so the study doesn't flash before the player.
        let hidesStudy = tab == .listen || (sharesPane && panel.tab == nil)
        VStack(spacing: 0) {
            if let tab {
                Picker(
                    strings.text("side_panel"),
                    selection: Binding(get: { tab }, set: panel.select)
                ) {
                    Text(strings.text("chapter_study")).tag(ReaderPaneCoordinator.Tab.study)
                    Text(strings.text("side_panel_listen")).tag(ReaderPaneCoordinator.Tab.listen)
                }
                .pickerStyle(.segmented)
                .labelsHidden()
                .frame(maxWidth: 360)
                .padding(.horizontal)
                .padding(.vertical, 8)
                .environment(\.locale, localization.locale)
            }
            ZStack {
                study
                    .opacity(hidesStudy ? 0 : 1)
                    .accessibilityHidden(hidesStudy)
                if tab == .listen {
                    ReaderListenPane(
                        emptyTitle: strings.text("side_panel_listen"),
                        emptyText: strings.text("side_panel_listen_empty"),
                        onListen: panel.listen
                    )
                        .background(Color(uiColor: .systemGroupedBackground))
                        .environment(\.locale, localization.locale)
                }
            }
        }
        .background(Color(uiColor: .systemGroupedBackground))
        .onAppear { count(isCompanion && pane.isWide) }
        .onDisappear { count(false) }
        .onChange(of: pane.isWide) { _, isWide in
            count(isCompanion && isWide)
        }
    }

    /// Counted as a pane only while it is on screen beside the reader; a page pushed over both takes it away, and
    /// it comes back with the page gone.
    private func count(_ isBeside: Bool) {
        guard isBeside != isCounted else { return }
        isCounted = isBeside
        if isBeside {
            ReaderPaneCoordinator.shared.paneAppeared()
        } else {
            ReaderPaneCoordinator.shared.paneDisappeared()
        }
    }
}

/// The listening player in the pane, with its own player ViewModel while the tab shows: the embedded one, which
/// never leaves the screen by itself.
private struct ReaderListenPane: View {
    let emptyTitle: String
    let emptyText: String
    let onListen: () -> Void

    @State private var model: ListeningPlayerScreenModel?

    var body: some View {
        Group {
            if let model {
                ListeningPlayerView(model: model, embedded: ListeningPlayerEmbedding(emptyTitle: emptyTitle, emptyText: emptyText, onListen: onListen))
            } else {
                Color.clear
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .onAppear {
            if model == nil {
                model = ListeningPlayerScreenModel(isEmbedded: true)
            }
        }
        .onDisappear {
            model?.clear()
            model = nil
        }
    }
}
