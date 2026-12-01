import Shared
import SwiftUI
import UIKit

/// One entry of the shared back stack as the SwiftUI root shows it, with the screen built for it once.
final class RootEntryRecord {
    let entry: NativeRootEntry
    private(set) var screen: (any NativeScreen)?
    /// The verse selection panel's height in points, home indicator included, as the panel reports it.
    private(set) var panelHeight: CGFloat = 0
    /// Whether the root asked its sheet to show, so it asks once per change, as `NativeSheetContent` does.
    var isSheetPresented = false
    /// The height of a bar at the screen's bottom (the reader's, the chat's composer) in points, measured from the
    /// window's bottom edge, which the root's snackbar stays above.
    private(set) var bottomOverlayHeight: CGFloat = 0
    /// Runs when the panel reports a new height, so its page lays it out again.
    var onPanelHeightChange: (() -> Void)?
    /// Runs when the screen reports a new bottom bar height, so the root moves its snackbar.
    var onBottomOverlayHeightChange: (() -> Void)?

    init(entry: NativeRootEntry, isWide: Bool) {
        self.entry = entry
        screen = entry.createScreen(
            isWide: isWide,
            onPanelHeightChange: { [weak self] height in
                self?.panelHeight = CGFloat(height.doubleValue)
                self?.onPanelHeightChange?()
                self?.onBottomOverlayHeightChange?()
            },
            onBottomOverlayHeightChange: { [weak self] height in
                self?.bottomOverlayHeight = CGFloat(height.doubleValue)
                self?.onBottomOverlayHeightChange?()
            }
        )
        // Compose hands every screen that follows the width its first value too (`WideLayoutEffect`).
        wideLayoutAware?.onWideLayoutChange(isWide: isWide)
    }

    var wideLayoutAware: (any NativeWideLayoutAware)? {
        screen as? NativeWideLayoutAware
    }
}

/// A page of the root's stack: an entry's screen, with on wide windows the study or the verse selection panel beside
/// it, and on narrow ones the panel over its bottom, as `StudyPanelScene` and `VerseSelectionScene` lay them out.
final class NativeRootPageController: UIViewController {
    let main: RootEntryRecord
    private let mainController: UIViewController
    private var detail: RootEntryRecord?
    private var panel: RootEntryRecord?
    private var isWide = false
    private var readingFraction: CGFloat = 0.4
    private var fractionRange: ClosedRange<CGFloat> = 0.3...0.6
    private var dragStartFraction: CGFloat = 0
    /// While the user drags the divider, the page keeps the drag's share instead of the committed one a render brings.
    private var isDraggingDivider = false
    private let divider = PaneDividerView()
    private let onReadingFractionCommit: (CGFloat) -> Void

    /// `content` stands in for the main entry's screen: the tab bar for the main route, or the page of a route the
    /// root can't draw yet.
    init(main: RootEntryRecord, content: UIViewController?, onReadingFractionCommit: @escaping (CGFloat) -> Void) {
        self.main = main
        mainController = content ?? main.screen?.viewController ?? UIViewController()
        self.onReadingFractionCommit = onReadingFractionCommit
        super.init(nibName: nil, bundle: nil)
    }

    @available(*, unavailable)
    required init?(coder: NSCoder) {
        fatalError("init(coder:) is not supported")
    }

    /// Whether this page shows the entry's screen, as its main entry, its study or its panel.
    func shows(_ record: RootEntryRecord) -> Bool {
        main === record || detail === record || panel === record
    }

    /// How much of the page's bottom its screens cover with a bar or the narrow verse selection panel, which the
    /// root's snackbar and background study card stay above.
    var bottomOverlayHeight: CGFloat {
        let panelHeight = isWide ? 0 : panel?.panelHeight ?? 0
        return max(main.bottomOverlayHeight, detail?.bottomOverlayHeight ?? 0, panelHeight)
    }

    /// The panel takes no back swipe: it closes through its own controls, which clear the selection, so a swipe
    /// would pop the reader under it while the shared stack only drops the panel.
    var acceptsBackSwipe: Bool {
        panel == nil
    }

    override func viewDidLoad() {
        super.viewDidLoad()
        view.backgroundColor = .systemBackground
        divider.isHidden = true
        divider.addGestureRecognizer(UIPanGestureRecognizer(target: self, action: #selector(dragDivider)))
        view.addSubview(divider)
        embed(mainController)
    }

    func update(
        detail: RootEntryRecord?,
        panel: RootEntryRecord?,
        isWide: Bool,
        readingFraction: CGFloat,
        fractionRange: ClosedRange<CGFloat>
    ) {
        loadViewIfNeeded()
        self.detail = detail
        self.panel = panel
        self.isWide = isWide
        if !isDraggingDivider {
            self.readingFraction = readingFraction
        }
        self.fractionRange = fractionRange
        panel?.onPanelHeightChange = { [weak self] in self?.view.setNeedsLayout() }
        // Screens that left this page (a study no longer beside its day) go, unless another page took them already.
        let kept = [mainController, detail?.screen?.viewController, panel?.screen?.viewController].compactMap { $0 }
        for child in children where !kept.contains(where: { $0 === child }) {
            unembed(child)
        }
        if let detailScreen = detail?.screen {
            embed(detailScreen.viewController)
        }
        if let panelScreen = panel?.screen {
            embed(panelScreen.viewController)
        }
        view.setNeedsLayout()
    }

    override func viewDidLayoutSubviews() {
        super.viewDidLayoutSubviews()
        let bounds = view.bounds
        let detailController = detail?.screen?.viewController
        let panelController = panel?.screen?.viewController
        // On wide windows the panel takes the study's place beside the reader.
        let sideController = isWide ? (panelController ?? detailController) : nil
        divider.isHidden = sideController == nil
        detailController?.view.isHidden = detailController !== sideController
        if let sideController {
            panelController?.view.isHidden = panelController !== sideController
            let mainWidth = (bounds.width * readingFraction).rounded()
            let sideX = mainWidth + PaneDividerView.width
            setFrame(of: mainController.view, CGRect(x: 0, y: 0, width: mainWidth, height: bounds.height))
            setFrame(of: divider, CGRect(x: mainWidth, y: 0, width: PaneDividerView.width, height: bounds.height))
            setFrame(
                of: sideController.view,
                CGRect(x: sideX, y: 0, width: max(bounds.width - sideX, 0), height: bounds.height)
            )
            return
        }
        setFrame(of: mainController.view, bounds)
        guard let panelController, let panel else { return }
        panelController.view.isHidden = false
        // At least a point until SwiftUI reports its height, so the hosted view is laid out to measure.
        let height = min(max(panel.panelHeight, 1), bounds.height * 0.9)
        panelController.view.frame = CGRect(x: 0, y: bounds.height - height, width: bounds.width, height: height)
    }

    /// Lays the panes out left to right, mirrored for a right-to-left language as Compose's `Row` does.
    private func setFrame(of view: UIView, _ frame: CGRect) {
        guard self.view.effectiveUserInterfaceLayoutDirection == .rightToLeft else {
            view.frame = frame
            return
        }
        view.frame = CGRect(
            x: self.view.bounds.width - frame.maxX,
            y: frame.minY,
            width: frame.width,
            height: frame.height
        )
    }

    @objc private func dragDivider(_ gesture: UIPanGestureRecognizer) {
        let width = view.bounds.width
        guard width > 0 else { return }
        let sign: CGFloat = view.effectiveUserInterfaceLayoutDirection == .rightToLeft ? -1 : 1
        switch gesture.state {
        case .began:
            isDraggingDivider = true
            dragStartFraction = readingFraction
        case .changed:
            let fraction = dragStartFraction + sign * gesture.translation(in: view).x / width
            readingFraction = min(max(fraction, fractionRange.lowerBound), fractionRange.upperBound)
            view.setNeedsLayout()
        case .ended, .cancelled, .failed:
            isDraggingDivider = false
            onReadingFractionCommit(readingFraction)
        default:
            break
        }
    }

    private func embed(_ child: UIViewController) {
        guard child.parent !== self else { return }
        if child.parent != nil {
            unembed(child)
        }
        addChild(child)
        view.insertSubview(child.view, belowSubview: divider)
        child.didMove(toParent: self)
    }

    private func unembed(_ child: UIViewController) {
        child.willMove(toParent: nil)
        child.view.removeFromSuperview()
        child.removeFromParent()
    }
}

/// The handle between the two panes, which the user drags to share the width, as `StudyPanelScene`'s divider.
private final class PaneDividerView: UIView {
    static let width: CGFloat = 20

    private let line = UIView()
    private let grip = UIView()

    override init(frame: CGRect) {
        super.init(frame: frame)
        backgroundColor = .systemBackground
        line.backgroundColor = .separator
        grip.backgroundColor = .tertiaryLabel
        grip.layer.cornerRadius = 2
        addSubview(line)
        addSubview(grip)
        isAccessibilityElement = false
    }

    @available(*, unavailable)
    required init?(coder: NSCoder) {
        fatalError("init(coder:) is not supported")
    }

    override func layoutSubviews() {
        super.layoutSubviews()
        let scale = window?.screen.scale ?? 2
        line.frame = CGRect(x: (bounds.width - 1 / scale) / 2, y: 0, width: 1 / scale, height: bounds.height)
        grip.frame = CGRect(x: (bounds.width - 4) / 2, y: (bounds.height - 32) / 2, width: 4, height: 32)
    }
}

/// The page of a route the SwiftUI root can't draw yet, which the user can close.
struct UnsupportedRouteView: View {
    let close: () -> Void
    @State private var localization = NativeLocalization.current()

    var body: some View {
        let strings = NativeRootText(localization: localization)
        ContentUnavailableView {
            Label(strings.text("unsupported_route_title"), systemImage: "hammer")
        } description: {
            Text(strings.text("unsupported_route_message"))
        } actions: {
            Button(strings.text("unsupported_route_close"), action: close)
                .buttonStyle(.borderedProminent)
        }
        .followingAppLanguage($localization)
    }
}
