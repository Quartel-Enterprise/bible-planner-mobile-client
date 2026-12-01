import Shared
import SwiftUI
import UIKit

/// Draws the shared back stack without Compose: each page of `NativeRootState` in a navigation stack, the main route
/// as the tab bar, and the sheet and dialog routes presented over them by their own `NativeSheetScreen`s.
///
/// The shared `AppBackStack` stays the source of truth: the stack only follows its state, and a back swipe that pops
/// a page tells `NativeRootNavigation`, whose next state then matches the stack again. Each screen keeps its
/// ViewModel until its entry leaves the back stack, as the Compose entry's `ViewModelStore` does.
final class NativeRootController: UIViewController, UINavigationControllerDelegate, UIGestureRecognizerDelegate {
    private let screenFactory: SwiftUINativeScreenFactory
    private let navigation: NativeRootNavigation
    private let session = NativeAppSession()
    private let stack = UINavigationController()
    /// Built with the main page, so a root torn down before its first page never builds the main ViewModel nor
    /// tracks a tab.
    private var tabsModel: NativeRootTabsModel?
    private var tabsController: UIViewController?
    private var watches: [any Watch] = []
    private var records: [ObjectIdentifier: RootEntryRecord] = [:]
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

    override func viewDidLoad() {
        super.viewDidLoad()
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
    }

    override func viewDidAppear(_ animated: Bool) {
        super.viewDidAppear(animated)
        applyTheme()
        if !hasForegrounded {
            hasForegrounded = true
            session.onForegrounded()
        }
    }

    override func viewDidLayoutSubviews() {
        super.viewDidLayoutSubviews()
        // RootAppNavDisplay's rule: wider than 700 points once the horizontal safe area is left out.
        let width = view.bounds.width - view.safeAreaInsets.left - view.safeAreaInsets.right
        let isWide = width > 700
        guard isWide != self.isWide else { return }
        self.isWide = isWide
        navigation.onWideLayoutChange(isWide: isWide)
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
            player.dismissSheet {
                player.viewController.willMove(toParent: nil)
                player.viewController.view.removeFromSuperview()
                player.viewController.removeFromParent()
                player.dispose()
            }
        default:
            leavingRecords.append(record)
            disposeLeavingRecordsIfSettled()
        }
    }

    private func renderPages(_ state: NativeRootState) {
        var newPages: [NativeRootPageController] = []
        for page in state.pages {
            guard let main = records[ObjectIdentifier(page.main)] else { continue }
            // Found by its entry, not its index, so a page keeps its controller when a page below it leaves.
            let pageController = pages.first { $0.main === main } ?? makePage(main: main)
            pageController.update(
                detail: page.detail.flatMap { records[ObjectIdentifier($0)] },
                panel: page.panel.flatMap { records[ObjectIdentifier($0)] },
                isWide: state.isWide,
                readingFraction: readingFraction,
                fractionRange: CGFloat(navigation.minReadingFraction)...CGFloat(navigation.maxReadingFraction)
            )
            newPages.append(pageController)
        }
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
        let isAnimated = view.window != nil && !stack.viewControllers.isEmpty && !joinsPageBelow
        stack.setViewControllers(newPages, animated: isAnimated)
        if !isAnimated {
            disposeLeavingRecordsIfSettled()
        }
    }

    private func makeTabsController() -> UIViewController {
        if let tabsController { return tabsController }
        let model = NativeRootTabsModel(screenFactory: screenFactory) { [weak self] tab in
            self?.navigation.onTabSelected(tab: tab.destination)
        }
        let controller = UIHostingController(rootView: NativeRootTabsView(model: model))
        tabsModel = model
        tabsController = controller
        return controller
    }

    private func makePage(main: RootEntryRecord) -> NativeRootPageController {
        let content: UIViewController?
        if main.entry.isMain {
            content = makeTabsController()
        } else if main.screen == nil {
            let entry = main.entry
            content = UIHostingController(rootView: UnsupportedRouteView(close: entry.popRoute))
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
                    addChild(controller)
                    controller.view.frame = CGRect(x: 0, y: 0, width: 1, height: 1)
                    controller.view.isUserInteractionEnabled = false
                    view.addSubview(controller.view)
                    controller.didMove(toParent: self)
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
        guard stack.transitionCoordinator == nil else { return }
        let leaving = leavingRecords
        leavingRecords = []
        leaving.forEach { $0.screen?.dispose() }
    }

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

    // MARK: App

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
}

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
