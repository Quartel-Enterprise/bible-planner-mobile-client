import Shared
import SwiftUI
#if os(iOS)
import UIKit
#else
import AppKit
#endif

/// Draws the shared back stack without Compose: each page of `NativeRootState` in a navigation stack, the main route
/// as the tab bar, and the sheet and dialog routes presented over them by their own `NativeSheetScreen`s.
///
/// Over the pages it draws what the Compose root draws over its screens: the snackbar every screen sends its messages
/// to, kept above the tab bar or the screen's bottom bar, and the card that follows the day studies generating in the
/// background.
///
/// The shared `AppBackStack` stays the source of truth: the stack only follows its state, and a back swipe that pops
/// a page tells `NativeRootNavigation`, whose next state then matches the stack again. Each screen keeps its
/// ViewModel until its entry leaves the back stack, as the Compose entry's `ViewModelStore` does.
///
/// On the Mac the page on top of the stack fills the window, without a push animation, and there is no back swipe:
/// each screen's back button, or the app's Back command (Command-[), goes back.
final class NativeRootController: PlatformViewController {
    private let screenFactory: SwiftUINativeScreenFactory
    private let navigation: NativeRootNavigation
    private let session = NativeAppSession()
    #if os(iOS)
    private let stack = UINavigationController()
    #else
    /// Holds the view of the page on top, under the overlays.
    private let pagesView = FlippedView()
    #endif
    private var overlays: NativeRootOverlays?
    private let snackbar = NativeRootSnackbarModel()
    private var snackbarController: PlatformViewController?
    /// Built with the main page, so a root torn down before its first page never builds the main ViewModel nor
    /// tracks a tab.
    private var tabsModel: NativeRootTabsModel?
    private var tabsController: PlatformViewController?
    private var watches: [any Watch] = []
    private var records: [ObjectIdentifier: RootEntryRecord] = [:]
    /// The tab last reported as shown, so only a change of tab closes the book beside the Books list.
    private var shownTab: RootTab?
    /// Set while a render ends the book beside the list (the window narrowed), whose page then shows at once: the
    /// book was on screen already, so it doesn't slide in again.
    private var endsBookPane = false
    /// How wide the book beside the Books list was last drawn, or nil with none.
    private var booksPaneWidth: CGFloat?
    /// The sheet route drawn beside the Profile tab instead of presented over it, and how wide; nil with none.
    private var profilePane: (record: RootEntryRecord, width: CGFloat)?
    /// The pages the stack shows, in order; a back swipe leaves the stack with fewer than these.
    private var pages: [NativeRootPageController] = []
    /// Screens whose entries left while their page may still slide away; disposed once the stack settles.
    private var leavingRecords: [RootEntryRecord] = []
    private var lastState: NativeRootState?
    private var isWide = false
    private var readingFraction: CGFloat = 0.4
    private var theme: Theme?
    private var hasForegrounded = false
    private var lifecycleObservers: [NSObjectProtocol] = []

    init(screenFactory: SwiftUINativeScreenFactory) {
        self.screenFactory = screenFactory
        navigation = NativeRootNavigation(screenFactory: screenFactory)
        super.init(nibName: nil, bundle: nil)
    }

    @available(*, unavailable)
    required init?(coder: NSCoder) {
        fatalError("init(coder:) is not supported")
    }

    #if os(macOS)
    override func loadView() {
        view = FlippedView()
    }
    #endif

    override func viewDidLoad() {
        super.viewDidLoad()
        #if os(iOS)
        view.backgroundColor = .systemBackground
        stack.setNavigationBarHidden(true, animated: false)
        stack.delegate = self
        // Every page draws its own navigation bar, so the stack's is hidden, which also turns its back swipe off.
        stack.interactivePopGestureRecognizer?.delegate = self
        addChild(stack)
        stack.view.frame = view.bounds
        stack.view.autoresizingMask = [.flexibleWidth, .flexibleHeight]
        view.addSubview(stack.view)
        stack.didMove(toParent: self)
        #else
        pagesView.frame = view.bounds
        pagesView.autoresizingMask = [.width, .height]
        view.addSubview(pagesView)
        #endif
        addOverlays()
        observeLifecycle()
        watches = [
            navigation.readingFractionWatcher.observe { [weak self] fraction in
                self?.readingFraction = CGFloat(fraction.floatValue)
                self?.renderLastState()
            },
            session.themeWatcher.observe { [weak self] theme in
                self?.theme = theme
                self?.applyTheme()
            },
            navigation.stateWatcher.observe { [weak self] state in self?.render(state) },
        ]
        if let overlays {
            watches.append(overlays.snackbarWatcher.observe { [weak self] message in self?.snackbar.enqueue(message) })
        }
    }

    #if os(iOS)
    override func viewDidAppear(_ animated: Bool) {
        super.viewDidAppear(animated)
        didAppear()
    }

    override func viewDidLayoutSubviews() {
        super.viewDidLayoutSubviews()
        didLayout()
    }
    #else
    override func viewDidAppear() {
        super.viewDidAppear()
        didAppear()
    }

    override func viewDidLayout() {
        super.viewDidLayout()
        didLayout()
    }
    #endif

    private func didAppear() {
        applyTheme()
        if !hasForegrounded {
            hasForegrounded = true
            session.onForegrounded()
        }
    }

    private func didLayout() {
        // RootAppNavDisplay's rule: wider than 700 points once the horizontal safe area is left out.
        let width = view.bounds.width - view.safeAreaInsets.left - view.safeAreaInsets.right
        let isWide = width > 700
        if isWide != self.isWide {
            self.isWide = isWide
            navigation.onWideLayoutChange(isWide: isWide)
        }
        // A window that crosses the width where a book shows beside the list, or resizes with one there, lays its
        // pages out again.
        if let lastState,
           bookBesideList(in: lastState)?.width != booksPaneWidth ||
           screenBesideProfile(in: lastState)?.width != profilePane?.width {
            render(lastState)
        }
        // After the width class, so a rotation places the card for the new one at once.
        layoutOverlays()
    }

    /// Ends the root: stops following the back stack and clears every screen and ViewModel it kept.
    func dispose() {
        watches.forEach { $0.cancel() }
        watches = []
        lifecycleObservers.forEach { NotificationCenter.default.removeObserver($0) }
        lifecycleObservers = []
        records.values.forEach { $0.screen?.dispose() }
        records = [:]
        leavingRecords.forEach { $0.screen?.dispose() }
        leavingRecords = []
        tabsModel?.clear()
        tabsModel = nil
        snackbar.clear()
        overlays?.dispose()
        overlays = nil
        BooksSidePane.shared.closeOpenBook = nil
        BooksSidePane.shared.openBookId = nil
        ProfileSidePane.shared.closeOpenPane = nil
        ProfileSidePane.shared.openKind = nil
        navigation.dispose()
        session.clear()
    }

    // MARK: Rendering

    private func renderLastState() {
        if let lastState {
            render(lastState)
        }
    }

    private func render(_ state: NativeRootState) {
        let previousIsWide = lastState?.isWide
        lastState = state
        let entries = state.pages.flatMap { page in [page.main, page.detail, page.panel].compactMap { $0 } } +
            state.overlays.map { $0.entry }
        let leaving = retireRecords(keeping: entries)
        // Before the new records, which are handed the width as they are built.
        if previousIsWide != nil, previousIsWide != state.isWide {
            records.values.forEach { $0.wideLayoutAware?.onWideLayoutChange(isWide: state.isWide) }
        }
        entries.forEach { entry in _ = record(for: entry, isWide: state.isWide) }
        renderPages(state)
        // The page on top decides how high the snackbar and the card sit.
        view.invalidateLayout()
        // After the pages, so a leaving page waits for their transition, and before the overlays, so a sheet that
        // replaces another one is presented once the leaving one started sliding away, not over it, where the leaving
        // sheet's dismissal (from its presenting controller) would take the new one with it.
        leaving.forEach(retire)
        renderOverlays(state.overlays)
    }

    private func record(for entry: NativeRootEntry, isWide: Bool) -> RootEntryRecord {
        let id = ObjectIdentifier(entry)
        if let record = records[id] { return record }
        let record = RootEntryRecord(entry: entry, isWide: isWide)
        record.onBottomOverlayHeightChange = { [weak self] in self?.view.invalidateLayout() }
        if record.screen == nil, !entry.isMain {
            dlog("No SwiftUI screen for \(entry.routeName) yet", tag: "NATIVE_ROOT")
        }
        records[id] = record
        return record
    }

    /// Drops the records of the entries that left the back stack and returns them.
    private func retireRecords(keeping entries: [NativeRootEntry]) -> [RootEntryRecord] {
        let keptIds = Set(entries.map { ObjectIdentifier($0) })
        let leaving = records.filter { !keptIds.contains($0.key) }.map(\.value)
        leaving.forEach { records[ObjectIdentifier($0.entry)] = nil }
        return leaving
    }

    private func retire(_ record: RootEntryRecord) {
        guard let screen = record.screen else { return }
        switch screen {
        case let sheet as NativeSheetScreen:
            // Its dispose also dismisses the sheet, which slides away on its own.
            sheet.dispose()
        case let player as NativeListeningPlayerScreen:
            player.dismissSheet { [weak self] in
                self?.unembed(player.viewController)
                player.dispose()
            }
        default:
            leavingRecords.append(record)
            disposeLeavingRecordsIfSettled()
        }
    }

    private func renderPages(_ state: NativeRootState) {
        var newPages: [NativeRootPageController] = []
        let bookBeside = bookBesideList(in: state)
        endsBookPane = booksPaneWidth != nil && bookBeside == nil
        // Before the pages take their screens, so a book knows where it is drawn on its first frame.
        tellBooksAboutPane(bookBeside, in: state)
        tellProfileAboutPane(screenBesideProfile(in: state))
        for page in state.pages {
            guard let main = records[ObjectIdentifier(page.main)] else { continue }
            // The book beside the Books list is drawn on the main page, not as a page of its own.
            if let bookBeside, bookBeside.record === main { continue }
            // Found by its entry, not its index, so a page keeps its controller when a page below it leaves.
            let pageController = pages.first { $0.main === main } ?? makePage(main: main)
            let trailingPane = main.entry.isMain ? (bookBeside ?? profilePane) : nil
            pageController.update(
                detail: page.detail.flatMap { records[ObjectIdentifier($0)] },
                panel: page.panel.flatMap { records[ObjectIdentifier($0)] },
                trailingPane: trailingPane?.record,
                trailingPaneWidth: trailingPane?.width ?? 0,
                isWide: state.isWide,
                readingFraction: readingFraction,
                fractionRange: CGFloat(navigation.minReadingFraction)...CGFloat(navigation.maxReadingFraction)
            )
            newPages.append(pageController)
        }
        show(newPages)
    }

    /// The book opened from the Books list, when the window is wide enough to show it beside the list: the route
    /// right above the main one. Only the Books list opens it there, and a tab switch pops it; the tab on screen is
    /// not asked, or the book would slide over the next tab as a page for the moment its pop takes to arrive. The
    /// shared back stack keeps it as any other page, as the Android and web hosts do; only where it is drawn changes.
    private func bookBesideList(in state: NativeRootState) -> (record: RootEntryRecord, width: CGFloat)? {
        guard let width = BooksSidePane.paneWidth(windowSize: view.bounds.size, sidebarWidth: sidebarWidth),
              state.pages.count >= 2, state.pages[0].main.isMain
        else { return nil }
        let page = state.pages[1]
        // Found by its screen, not by its route's class name, which Swift only gets for the logs.
        guard page.detail == nil, page.panel == nil,
              let record = records[ObjectIdentifier(page.main)], record.screen is BesideListScreen
        else { return nil }
        return (record, width)
    }

    /// The list closes the open book before it opens another, and every book screen learns
    /// whether it is the one beside the list, so it closes with an X there and goes back anywhere else.
    private func tellBooksAboutPane(_ bookBeside: (record: RootEntryRecord, width: CGFloat)?, in state: NativeRootState) {
        BooksSidePane.shared.closeOpenBook = bookBeside.map { book in { book.record.entry.popRoute() } }
        BooksSidePane.shared.openBookId = (bookBeside?.record.screen as? BesideListScreen)?.listItemId
        for record in records.values {
            (record.screen as? BesideListScreen)?.setBesideList(record === bookBeside?.record)
        }
        booksPaneWidth = bookBeside?.width
    }

    /// The profile's screen (the theme, the language, the study suggestion, the account details) that a wide window
    /// draws beside the Profile tab, as the system's Settings do, instead of presenting it as a sheet: the sheet route
    /// on top while the Profile tab is the page on screen. The shared back stack keeps it as the sheet route it is;
    /// only where it is drawn changes. A sheet already presented stays one when the window widens, since a sheet
    /// can't join a page while it slides away; one beside the profile becomes a sheet when the window narrows.
    private func screenBesideProfile(in state: NativeRootState) -> (record: RootEntryRecord, width: CGFloat)? {
        guard state.pages.count == 1, state.pages[0].main.isMain,
              let width = BooksSidePane.paneWidth(windowSize: view.bounds.size, sidebarWidth: sidebarWidth)
        else { return nil }
        let shown = state.overlays.filter { $0.isShown }
        // The first one shown: an alert or a sheet it opens later is presented over the window, as over any screen.
        guard let overlay = shown.first, let record = records[ObjectIdentifier(overlay.entry)],
              let sheet = record.screen as? SwiftUISheetScreen, sheet.profilePaneKind != nil,
              !record.isSheetPresented,
              // Only the Profile tab opens one beside it. One already there stays until the pop a change of tab asked
              // for arrives, or it would slide over the next tab as a sheet for that moment.
              shownTab == .profile || record === profilePane?.record
        else { return nil }
        return (record, width)
    }

    /// The profile marks the row whose screen is beside it and closes that screen before it opens another.
    private func tellProfileAboutPane(_ pane: (record: RootEntryRecord, width: CGFloat)?) {
        if profilePane?.record !== pane?.record {
            if let leaving = profilePane?.record {
                (leaving.screen as? SwiftUISheetScreen)?.setShownInPane(false, popRoute: leaving.entry.popRoute)
            }
            if let arriving = pane?.record {
                (arriving.screen as? SwiftUISheetScreen)?.setShownInPane(true, popRoute: arriving.entry.popRoute)
            }
        }
        profilePane = pane
        let openKind = (pane?.record.screen as? SwiftUISheetScreen)?.profilePaneKind
        // Only on a change: every render passes here, and each write redraws the observing profile.
        if ProfileSidePane.shared.openKind != openKind {
            ProfileSidePane.shared.openKind = openKind
        }
        ProfileSidePane.shared.closeOpenPane = pane.map { pane in { [weak self] in self?.closeProfilePane(pane.record) } }
    }

    private func closeProfilePane(_ record: RootEntryRecord) {
        (record.screen as? SwiftUISheetScreen)?.closeFromPane(popRoute: record.entry.popRoute)
    }

    #if os(iOS)
    private func show(_ newPages: [NativeRootPageController]) {
        let isUnchanged = newPages.count == stack.viewControllers.count &&
            zip(newPages, stack.viewControllers).allSatisfy { $0 === $1 }
        pages = newPages
        guard !isUnchanged else { return }
        // A page whose screen now sits beside the page below it (a study joining its day as the window widens) would
        // slide away empty, so it leaves at once.
        let leavingPages = stack.viewControllers.compactMap { $0 as? NativeRootPageController }
            .filter { leavingPage in !newPages.contains { $0 === leavingPage } }
        let joinsPageBelow = leavingPages.contains { leavingPage in
            newPages.contains { $0.shows(leavingPage.main) }
        }
        let isAnimated = view.window != nil && !stack.viewControllers.isEmpty && !joinsPageBelow && !endsBookPane
        stack.setViewControllers(newPages, animated: isAnimated)
        if !isAnimated {
            disposeLeavingRecordsIfSettled()
        }
    }

    #else
    /// Only the page on top is in the window, so only its screens hand their title and toolbar to the window.
    private func show(_ newPages: [NativeRootPageController]) {
        let previousTop = pages.last
        pages = newPages
        let top = newPages.last
        guard top !== previousTop else { return }
        if let previousTop, previousTop.parent === self {
            unembed(previousTop)
        }
        guard let top else { return }
        top.view.frame = pagesView.bounds
        top.view.autoresizingMask = [.width, .height]
        embed(top, in: pagesView)
        disposeLeavingRecordsIfSettled()
    }
    #endif

    private func makeTabsController() -> PlatformViewController {
        if let tabsController { return tabsController }
        let model = NativeRootTabsModel(screenFactory: screenFactory) { [weak self] tab in
            // A book beside the Books list leaves with its tab, or it would show beside the other tabs. Only on a
            // change of tab: the model also reports the tab it starts on, with a restored book already there.
            if let shownTab = self?.shownTab, shownTab != tab {
                BooksSidePane.shared.closeOpenBook?()
                // So does the screen beside the profile.
                ProfileSidePane.shared.closeOpenPane?()
            }
            self?.shownTab = tab
            self?.navigation.onTabSelected(tab: tab.destination)
        }
        model.onBottomInsetChange = { [weak self] in self?.view.invalidateLayout() }
        let controller = PlatformHostingController(rootView: NativeRootTabsView(model: model))
        tabsModel = model
        tabsController = controller
        return controller
    }

    private func makePage(main: RootEntryRecord) -> NativeRootPageController {
        let content: PlatformViewController?
        if main.entry.isMain {
            content = makeTabsController()
        } else if main.screen == nil {
            let entry = main.entry
            content = PlatformHostingController(rootView: UnsupportedRouteView(close: entry.popRoute))
        } else {
            content = nil
        }
        return NativeRootPageController(main: main, content: content) { [weak self] fraction in
            self?.readingFraction = fraction
            self?.navigation.onReadingFractionCommit(fraction: Float(fraction))
        }
    }

    /// Presents each sheet while only overlays are above it, and has it step aside while a page is, as
    /// `NativeSheetContent` does; the listening player presents its own sheet from a point-sized view.
    private func renderOverlays(_ overlays: [RootOverlay<NativeRootEntry>]) {
        for overlay in overlays {
            guard let record = records[ObjectIdentifier(overlay.entry)], let screen = record.screen else { continue }
            switch screen {
            case let sheet as NativeSheetScreen:
                // Drawn beside the Profile tab by its page, not presented.
                if record === profilePane?.record { continue }
                if overlay.isShown, !record.isSheetPresented {
                    record.isSheetPresented = true
                    let entry = record.entry
                    sheet.present(host: self, popRoute: entry.popRoute)
                } else if !overlay.isShown, record.isSheetPresented {
                    record.isSheetPresented = false
                    sheet.dismissSheet()
                }
            case let player as NativeListeningPlayerScreen:
                let controller = player.viewController
                if controller.parent == nil {
                    // It presents its sheet once its view is on screen, unless asked to step aside first.
                    controller.view.frame = CGRect(x: 0, y: 0, width: 1, height: 1)
                    #if os(iOS)
                    controller.view.isUserInteractionEnabled = false
                    #endif
                    embed(controller)
                    record.isSheetPresented = true
                }
                // Steps aside under a page pushed over it and comes back, as `SheetExitAnimationEffect` has it.
                if overlay.isShown, !record.isSheetPresented {
                    record.isSheetPresented = true
                    player.presentSheet()
                } else if !overlay.isShown, record.isSheetPresented {
                    record.isSheetPresented = false
                    player.dismissSheet {}
                }
            default:
                continue
            }
        }
    }

    private func disposeLeavingRecordsIfSettled() {
        #if os(iOS)
        guard stack.transitionCoordinator == nil else { return }
        #endif
        let leaving = leavingRecords
        leavingRecords = []
        leaving.forEach { $0.screen?.dispose() }
    }

    // MARK: Overlays

    /// The card and the snackbar sit over the pages, under the sheets the root presents, as in the Compose root. Each
    /// view only takes the room its content reports, so the screens below keep their taps.
    private func addOverlays() {
        let overlays = NativeRootOverlays(screenFactory: screenFactory) { [weak self] in
            self?.view.invalidateLayout()
        }
        self.overlays = overlays
        embedOverlay(overlays.card.viewController)
        snackbar.onLayoutChange = { [weak self] in self?.view.invalidateLayout() }
        let snackbarController = PlatformHostingController(rootView: NativeRootSnackbarView(model: snackbar))
        #if os(iOS)
        snackbarController.view.backgroundColor = .clear
        #endif
        snackbarController.safeAreaRegions = []
        embedOverlay(snackbarController)
        self.snackbarController = snackbarController
    }

    private func embedOverlay(_ controller: PlatformViewController) {
        controller.view.isHidden = true
        embed(controller)
    }

    /// How far from the bottom edge the snackbar and the narrow card stay: above the tab bar on the main page, above
    /// the bar of the screen on top (the reader's, the chat's composer), and above the home indicator.
    private var overlayBottomInset: CGFloat {
        let covered: CGFloat
        if let top = pages.last {
            covered = top.main.entry.isMain ? tabsModel?.bottomInset ?? 0 : top.bottomOverlayHeight
        } else {
            covered = 0
        }
        return max(view.safeAreaInsets.bottom, covered)
    }

    /// The Mac's tab sidebar, which stays beside the Books list when a book opens beside it; zero on iOS. The
    /// sidebar's usual width, not a measure: the tabs report their content's width, which a readable column or a
    /// tab not shown yet makes narrower than the room beside the sidebar.
    private var sidebarWidth: CGFloat {
        #if os(iOS)
        0
        #else
        BooksSidePane.usualSidebarWidth
        #endif
    }

    /// How far the Mac's tab sidebar covers the leading side of the main page, so the overlays stay beside it.
    private var overlayLeadingInset: CGFloat {
        guard let top = pages.last, top.main.entry.isMain, let contentWidth = tabsModel?.contentWidth else { return 0 }
        let safeArea = view.safeAreaInsets
        // A book beside the Books list narrows the tab view, which is not the sidebar growing.
        let paneWidth = booksPaneWidth ?? profilePane?.width ?? 0
        return max(0, view.bounds.width - paneWidth - safeArea.left - safeArea.right - contentWidth)
    }

    private func layoutOverlays() {
        guard let overlays else { return }
        let bounds = view.bounds
        let leadingInset = overlayLeadingInset
        let isRightToLeft = view.isRightToLeft
        // The sidebar sits on the leading side, so it counts as that side's safe area.
        var safeArea = view.safeAreaInsets
        if isRightToLeft {
            safeArea.right += leadingInset
        } else {
            safeArea.left += leadingInset
        }
        let bottomInset = overlayBottomInset

        // The card goes where the shared one does (`DayStudyBackgroundCardLayout`): bottom trailing on wide windows,
        // across the width on narrow ones, above the tab bar or the screen's bottom bar on both.
        var coveredAboveBar: CGFloat = 0
        defer { RootBottomOverlay.shared.report(height: coveredAboveBar) }
        let cardView: PlatformView = overlays.card.viewController.view
        let cardHost = overlays.cardHost
        cardView.isHidden = !cardHost.isHosted
        if cardHost.isHosted {
            let layout = DayStudyBackgroundCardLayout.shared
            // At least a point until SwiftUI reports its height, so the hosted view is laid out to measure.
            let height = max(CGFloat(cardHost.heightPoints), 1)
            let frame: CGRect
            if isWide {
                let edge = CGFloat(layout.WIDE_EDGE_PADDING_DP)
                let width = min(CGFloat(layout.WIDE_CARD_WIDTH_DP), bounds.width - safeArea.left - safeArea.right - 2 * edge)
                // The trailing corner: the right one, or the left one in a right to left language.
                frame = CGRect(
                    x: isRightToLeft ? safeArea.left + edge : bounds.width - safeArea.right - edge - width,
                    y: bounds.height - bottomInset - edge - height,
                    width: width,
                    height: height
                )
            } else {
                let horizontal = CGFloat(layout.NARROW_HORIZONTAL_PADDING_DP)
                frame = CGRect(
                    x: safeArea.left + horizontal,
                    y: bounds.height - bottomInset - CGFloat(layout.NARROW_BOTTOM_PADDING_DP) - height,
                    width: bounds.width - safeArea.left - safeArea.right - 2 * horizontal,
                    height: height
                )
            }
            cardView.frame = frame
            coveredAboveBar = bounds.height - bottomInset - frame.minY
        }

        guard let snackbarView = snackbarController?.view else { return }
        snackbarView.isHidden = !snackbar.isHosted
        if snackbar.isHosted {
            let margin: CGFloat = 12
            let width = min(bounds.width - safeArea.left - safeArea.right - 2 * margin, 600)
            let height = max(snackbar.height, 1)
            snackbarView.frame = CGRect(
                x: safeArea.left + (bounds.width - safeArea.left - safeArea.right - width) / 2,
                y: bounds.height - bottomInset - margin - height,
                width: width,
                height: height
            )
            coveredAboveBar = max(coveredAboveBar, margin + height)
        }
    }

    // MARK: App

    #if os(iOS)
    /// The window follows the in-app theme, as `MainViewController` has it follow Compose's.
    private func applyTheme() {
        guard let theme else { return }
        let style: UIUserInterfaceStyle
        switch theme.name {
        case "LIGHT": style = .light
        case "DARK": style = .dark
        default: style = .unspecified
        }
        overrideUserInterfaceStyle = style
        view.window?.overrideUserInterfaceStyle = style
    }

    /// The app's foreground and background, which `AppRoot` follows through the Compose lifecycle.
    private func observeLifecycle() {
        let center = NotificationCenter.default
        lifecycleObservers = [
            center.addObserver(
                forName: UIApplication.willEnterForegroundNotification,
                object: nil,
                queue: .main
            ) { [weak self] _ in
                self?.session.onForegrounded()
            },
            center.addObserver(
                forName: UIApplication.didEnterBackgroundNotification,
                object: nil,
                queue: .main
            ) { [weak self] _ in
                self?.session.onBackgrounded()
            },
        ]
    }
    #else
    /// The app follows the in-app theme.
    private func applyTheme() {
        guard let theme else { return }
        switch theme.name {
        case "LIGHT": NSApplication.shared.appearance = NSAppearance(named: .aqua)
        case "DARK": NSApplication.shared.appearance = NSAppearance(named: .darkAqua)
        default: NSApplication.shared.appearance = nil
        }
    }

    /// The app becoming active or not, which `AppRoot` follows through the Compose lifecycle, and the Back command.
    private func observeLifecycle() {
        let center = NotificationCenter.default
        lifecycleObservers = [
            center.addObserver(
                forName: NSApplication.didBecomeActiveNotification,
                object: nil,
                queue: .main
            ) { [weak self] _ in
                guard let self, self.hasForegrounded else { return }
                self.session.onForegrounded()
            },
            center.addObserver(
                forName: NSApplication.didResignActiveNotification,
                object: nil,
                queue: .main
            ) { [weak self] _ in
                self?.session.onBackgrounded()
            },
            center.addObserver(forName: .nativeRootGoBack, object: nil, queue: .main) { [weak self] _ in
                self?.goBack()
            },
        ]
    }

    /// The Back command: the shared stack pops its top page, as a back swipe does on iOS. Not while a sheet or dialog
    /// route is on top, which closes through its own controls or Escape (and may refuse to, as delete account does).
    private func goBack() {
        // The screen beside the profile is a sheet route, and still what Back closes, unless a sheet or dialog is shown
        // over it: that one closes through its own controls, and the pane's ViewModel would leave under it (or pop it).
        if let profilePane {
            if lastState?.overlays.last(where: { $0.isShown })?.entry === profilePane.record.entry {
                closeProfilePane(profilePane.record)
            }
            return
        }
        guard lastState?.overlays.contains(where: { $0.isShown }) != true else { return }
        // The book beside the Books list is no page of its own, and still what Back closes.
        if pages.count == 1, booksPaneWidth != nil {
            BooksSidePane.shared.closeOpenBook?()
            return
        }
        guard pages.count > 1, pages.last?.acceptsBackSwipe == true else { return }
        navigation.navigateBack()
    }
    #endif
}

#if os(iOS)
extension NativeRootController: UINavigationControllerDelegate, UIGestureRecognizerDelegate {
    // MARK: Back swipe

    func gestureRecognizerShouldBegin(_ gestureRecognizer: UIGestureRecognizer) -> Bool {
        guard gestureRecognizer === stack.interactivePopGestureRecognizer else { return true }
        guard stack.viewControllers.count > 1, stack.transitionCoordinator == nil else { return false }
        return (stack.topViewController as? NativeRootPageController)?.acceptsBackSwipe ?? false
    }

    /// Only a back swipe the user finishes pops the shared stack: the stack never drops a page on its own otherwise,
    /// so a page count that differs for any other reason (a call UIKit ignored mid-transition) changes nothing.
    func navigationController(
        _ navigationController: UINavigationController,
        willShow viewController: UIViewController,
        animated: Bool
    ) {
        guard let coordinator = navigationController.transitionCoordinator, coordinator.isInteractive,
              let leavingPage = coordinator.viewController(forKey: .from) as? NativeRootPageController
        else { return }
        coordinator.animate(alongsideTransition: nil) { [weak self] context in
            guard !context.isCancelled else { return }
            self?.finishBackSwipe(leaving: leavingPage)
        }
    }

    func navigationController(
        _ navigationController: UINavigationController,
        didShow viewController: UIViewController,
        animated: Bool
    ) {
        disposeLeavingRecordsIfSettled()
    }

    /// The shared stack pops what the page showed (the study beside a day leaves with it), and its next state matches
    /// the stack again.
    private func finishBackSwipe(leaving leavingPage: NativeRootPageController) {
        guard pages.contains(where: { $0 === leavingPage }) else { return }
        pages.removeAll { $0 === leavingPage }
        navigation.navigateBack()
    }
}
#else
extension Notification.Name {
    /// Posted by the Mac app's Back command, which the root on screen follows.
    static let nativeRootGoBack = Notification.Name("NativeRootGoBack")
}
#endif

#if os(iOS)
/// The SwiftUI root of the app, drawing the shared back stack with `NativeRootController` instead of Compose.
struct NativeRootView: UIViewControllerRepresentable {
    let nativeScreenFactory: SwiftUINativeScreenFactory

    func makeUIViewController(context: Context) -> NativeRootController {
        NativeRootController(screenFactory: nativeScreenFactory)
    }

    func updateUIViewController(_ uiViewController: NativeRootController, context: Context) {}

    static func dismantleUIViewController(_ uiViewController: NativeRootController, coordinator: ()) {
        uiViewController.dispose()
    }
}
#else
/// The SwiftUI root of the Mac app, drawing the shared back stack with `NativeRootController`.
struct NativeRootView: NSViewControllerRepresentable {
    let nativeScreenFactory: SwiftUINativeScreenFactory

    func makeNSViewController(context: Context) -> NativeRootController {
        NativeRootController(screenFactory: nativeScreenFactory)
    }

    func updateNSViewController(_ nsViewController: NativeRootController, context: Context) {}

    static func dismantleNSViewController(_ nsViewController: NativeRootController, coordinator: ()) {
        nsViewController.dispose()
    }
}
#endif
