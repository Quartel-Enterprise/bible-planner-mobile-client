import Observation
import Shared
import SwiftUI

/// What the pane beside a wide reader shows: the chapter's study or the listening player. One for the app, since the
/// reader and the pane beside it are separate screens: the reader's listen button turns the pane to listening, and
/// the pane's empty listening tab starts the reader's chapter.
@Observable
final class ReaderSidePanel {
    static let shared = ReaderSidePanel()

    enum Tab: String, CaseIterable {
        case study
        case listen
    }

    /// The study is the default; the last choice is kept across launches.
    var tab: Tab {
        didSet {
            UserDefaults.standard.set(tab.rawValue, forKey: Self.tabKey)
        }
    }

    /// How many panes show the selector; none on narrow windows, where listening opens the player's sheet instead.
    private var shownCount = 0
    /// Starts listening to the chapter at the top of the reader beside the pane.
    @ObservationIgnored var onListen: (() -> Void)?

    private static let tabKey = "readerSidePanelTab"

    private init() {
        tab = UserDefaults.standard.string(forKey: Self.tabKey).flatMap(Tab.init) ?? .study
    }

    var isShown: Bool {
        shownCount > 0
    }

    func paneAppeared() {
        shownCount += 1
    }

    func paneDisappeared() {
        shownCount = max(shownCount - 1, 0)
    }
}

/// Whether the root lays the app out wide, for a view that can't measure the window from inside its pane.
@Observable
final class WideLayoutState {
    var isWide: Bool

    init(isWide: Bool) {
        self.isWide = isWide
    }
}

/// The chapter study, and beside a wide reader the selector that turns the pane to the listening player.
struct ReaderSidePanelView<Study: View>: View {
    let layout: WideLayoutState
    @ViewBuilder let study: Study

    @State private var localization = NativeLocalization.current()

    var body: some View {
        if layout.isWide {
            let panel = ReaderSidePanel.shared
            let strings = ReadText(localization: localization, bookNames: [:])
            VStack(spacing: 0) {
                Picker(
                    strings.text("side_panel"),
                    selection: Binding(get: { panel.tab }, set: { panel.tab = $0 })
                ) {
                    Text(strings.text("chapter_study")).tag(ReaderSidePanel.Tab.study)
                    Text(strings.text("side_panel_listen")).tag(ReaderSidePanel.Tab.listen)
                }
                .pickerStyle(.segmented)
                .labelsHidden()
                .frame(maxWidth: 360)
                .padding(.horizontal)
                .padding(.vertical, 8)
                switch panel.tab {
                case .study:
                    study
                case .listen:
                    ReaderListenPane(emptyText: strings.text("side_panel_listen_empty"), onListen: panel.onListen)
                }
            }
            .background(Color(uiColor: .systemGroupedBackground))
            .environment(\.locale, localization.locale)
            .onAppear(perform: panel.paneAppeared)
            .onDisappear(perform: panel.paneDisappeared)
        } else {
            study
        }
    }
}

/// The listening player in the pane, with its own player ViewModel while the tab shows.
private struct ReaderListenPane: View {
    let emptyText: String
    let onListen: (() -> Void)?

    @State private var model: ListeningPlayerScreenModel?

    var body: some View {
        Group {
            if let model {
                ListeningPlayerView(model: model, embedded: ListeningPlayerEmbedding(emptyText: emptyText, onListen: onListen))
            } else {
                Color.clear
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .onAppear {
            if model == nil {
                model = ListeningPlayerScreenModel()
            }
        }
        .onDisappear {
            model?.clear()
            model = nil
        }
    }
}
