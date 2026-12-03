import Observation
import Shared
import SwiftUI
#if os(iOS)
import UIKit
#else
import AppKit
#endif

/// The main route's tabs, mirrored from `MainNavRouteDestination` so each maps to its text and SF Symbol.
enum RootTab: Hashable {
    case plans
    case books
    case profile

    init?(route: Any) {
        switch route {
        case is MainNavRouteDestinationPlans: self = .plans
        case is MainNavRouteDestinationBooks: self = .books
        case is MainNavRouteDestinationProfile: self = .profile
        default: return nil
        }
    }

    var destination: any MainNavRouteDestination {
        switch self {
        case .plans: MainNavRouteDestinationPlans.shared
        case .books: MainNavRouteDestinationBooks.shared
        case .profile: MainNavRouteDestinationProfile.shared
        }
    }

    /// The symbols the shared main screen gives the iOS tab bar; the tab bar fills the selected one.
    var symbol: String {
        switch self {
        case .plans: "calendar"
        case .books: "book"
        case .profile: "person.crop.circle"
        }
    }
}

struct NativeRootText: LocalizedStringTable {
    static let table = "NativeRoot"

    let localization: NativeLocalization

    /// Each tab is named by its screen's title, so the tab bar and the screen never disagree.
    func tabTitle(_ tab: RootTab) -> String {
        switch tab {
        case .plans: localization.text("title", table: "ReadingPlan")
        case .books: localization.text("title", table: "Books")
        case .profile: localization.text("title", table: "Profile")
        }
    }
}

/// Keeps the main screen's ViewModel and the tabs' screens, each built the first time its tab shows and kept while the
/// main route stays, as the Compose main screen keeps each tab's entry.
@Observable
final class NativeRootTabsModel {
    private(set) var selected: RootTab = .plans

    @ObservationIgnored private let connection: ViewModelConnection<MainScreenViewModel>
    @ObservationIgnored private let screenFactory: NativeScreenFactory
    @ObservationIgnored private let onTabShown: (RootTab) -> Void
    @ObservationIgnored private var screens: [RootTab: any NativeScreen] = [:]
    /// How far each tab's bottom is covered by the tab bar and the home indicator, in points.
    @ObservationIgnored private var bottomInsets: [RootTab: CGFloat] = [:]
    /// How wide each tab's content is once the sidebar and the window's safe area are left out, in points (the Mac).
    @ObservationIgnored private var contentWidths: [RootTab: CGFloat] = [:]
    /// Runs when the shown tab's bottom inset or content width changes, so the root moves its snackbar and card above
    /// the tab bar and beside the Mac's sidebar.
    @ObservationIgnored var onBottomInsetChange: (() -> Void)?

    init(screenFactory: NativeScreenFactory, onTabShown: @escaping (RootTab) -> Void) {
        self.screenFactory = screenFactory
        self.onTabShown = onTabShown
        connection = ViewModelConnection { try NativeViewModels.shared.createMain() }
        connection.watch { viewModel in
            [
                viewModel.actionWatcher.observe { [weak self] action in
                    guard let switchTab = action as? MainScreenUiActionNavigateToBottomRoute,
                          let tab = RootTab(route: switchTab.route) else { return }
                    self?.show(tab)
                },
            ]
        }
        onTabShown(selected)
    }

    /// A tap on a tab: it shows at once, and the ViewModel tracks the click and confirms the switch.
    func select(_ tab: RootTab) {
        show(tab)
        connection.viewModel?.onEvent(event: MainScreenUiEventBottomNavItemClicked(route: tab.destination))
    }

    func screen(for tab: RootTab) -> any NativeScreen {
        if let screen = screens[tab] { return screen }
        let screen: any NativeScreen
        switch tab {
        case .plans: screen = screenFactory.createReadingPlanScreen()
        case .books: screen = screenFactory.createBooksScreen()
        case .profile: screen = screenFactory.createProfileScreen()
        }
        screens[tab] = screen
        return screen
    }

    /// The shown tab's bottom inset: the tab bar's height on narrow windows, only the home indicator where the tabs
    /// sit at the top, and none on the Mac, whose tabs sit in the sidebar.
    var bottomInset: CGFloat {
        // Every tab sits over the same tab bar, so a tab shown for the first time takes another tab's inset until its
        // own arrives.
        bottomInsets[selected] ?? bottomInsets.values.first ?? 0
    }

    func reportBottomInset(_ inset: CGFloat, for tab: RootTab) {
        guard bottomInsets[tab] != inset else { return }
        bottomInsets[tab] = inset
        if tab == selected {
            onBottomInsetChange?()
        }
    }

    /// The shown tab's content width, nil until a tab reports one (only the Mac does, for its sidebar).
    var contentWidth: CGFloat? {
        contentWidths[selected] ?? contentWidths.values.first
    }

    func reportContentWidth(_ width: CGFloat, for tab: RootTab) {
        guard contentWidths[tab] != width else { return }
        contentWidths[tab] = width
        if tab == selected {
            onBottomInsetChange?()
        }
    }

    func clear() {
        screens.values.forEach { $0.dispose() }
        screens = [:]
        connection.clear()
    }

    private func show(_ tab: RootTab) {
        guard tab != selected else { return }
        selected = tab
        onTabShown(tab)
        onBottomInsetChange?()
    }
}

/// The main route drawn by SwiftUI: the system tab bar over the tabs' SwiftUI screens.
struct NativeRootTabsView: View {
    let model: NativeRootTabsModel
    @State private var localization = NativeLocalization.current()

    var body: some View {
        let strings = NativeRootText(localization: localization)
        TabView(selection: selection) {
            tab(.plans, strings: strings)
            tab(.books, strings: strings)
            tab(.profile, strings: strings)
        }
        #if os(macOS)
        // The Mac's tabs in the sidebar, the Mac's counterpart of a navigation rail, as in Blitz Split, instead of
        // segments in the toolbar.
        .tabViewStyle(.sidebarAdaptable)
        #endif
        .followingAppLanguage($localization)
    }

    private func tab(_ tab: RootTab, strings: NativeRootText) -> some TabContent<RootTab> {
        SwiftUI.Tab(strings.tabTitle(tab), systemImage: tab.symbol, value: tab) {
            ZStack {
                // The tab's safe area ends above the tab bar, which the root's snackbar and card stay above.
                GeometryReader { proxy in
                    Color.clear.onChange(of: proxy.safeAreaInsets.bottom, initial: true) { _, inset in
                        model.reportBottomInset(inset, for: tab)
                    }
                    #if os(macOS)
                    // The sidebar takes the leading side, so the root keeps its snackbar and card beside it.
                    .onChange(of: proxy.size.width - proxy.safeAreaInsets.leading - proxy.safeAreaInsets.trailing, initial: true) { _, width in
                        model.reportContentWidth(width, for: tab)
                    }
                    #endif
                }
                .ignoresSafeArea()
                NativeTabScreenView(tab: tab, model: model)
                    #if os(macOS)
                    // Only the top and bottom: the screen stays beside the sidebar where it floats over the content.
                    .ignoresSafeArea(edges: .vertical)
                    #else
                    .ignoresSafeArea()
                    #endif
            }
        }
    }

    private var selection: Binding<RootTab> {
        Binding(
            get: { model.selected },
            set: { tab in model.select(tab) }
        )
    }
}

#if os(iOS)
/// Hosts a tab's screen, built when its view is first needed; the model keeps and disposes it.
private struct NativeTabScreenView: UIViewControllerRepresentable {
    let tab: RootTab
    let model: NativeRootTabsModel

    func makeUIViewController(context: Context) -> UIViewController {
        model.screen(for: tab).viewController
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}
#else
/// Hosts a tab's screen in AppKit, as above.
private struct NativeTabScreenView: NSViewControllerRepresentable {
    let tab: RootTab
    let model: NativeRootTabsModel

    func makeNSViewController(context: Context) -> NSViewController {
        /*
         * Why: the sidebar style builds each tab's content twice, and an AppKit view has one superview, so handing both
         * the model's screen let one host take its view and the other's teardown leave it in no window: a blank pane.
         * Each host gets its own container, and the one in the window takes the screen.
         */
        TabScreenContainerController(screen: model.screen(for: tab).viewController)
    }

    func updateNSViewController(_ nsViewController: NSViewController, context: Context) {}
}

/// Holds a tab's screen while its own view is in a window.
private final class TabScreenContainerController: NSViewController {
    private let screen: NSViewController

    init(screen: NSViewController) {
        self.screen = screen
        super.init(nibName: nil, bundle: nil)
    }

    @available(*, unavailable)
    required init?(coder: NSCoder) {
        fatalError("init(coder:) is not supported")
    }

    override func loadView() {
        view = WindowObservingView { [weak self] in self?.takeScreen() }
    }

    private func takeScreen() {
        guard view.window != nil, screen.view.superview !== view else { return }
        screen.removeFromParent()
        addChild(screen)
        screen.view.frame = view.bounds
        screen.view.autoresizingMask = [.width, .height]
        view.addSubview(screen.view)
    }
}

/// Tells its owner when it moves into a window.
private final class WindowObservingView: NSView {
    private let onWindowChange: () -> Void

    init(onWindowChange: @escaping () -> Void) {
        self.onWindowChange = onWindowChange
        super.init(frame: .zero)
    }

    @available(*, unavailable)
    required init?(coder: NSCoder) {
        fatalError("init(coder:) is not supported")
    }

    override func viewDidMoveToWindow() {
        super.viewDidMoveToWindow()
        onWindowChange()
    }
}
#endif
