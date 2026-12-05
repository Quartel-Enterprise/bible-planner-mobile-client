import Shared
import SwiftUI
#if os(iOS)
import UIKit
#else
import AppKit
#endif

/// A page of the root's stack: an entry's screen, with on wide windows the study or the verse selection panel beside
/// it, and on narrow ones the panel over its bottom, as `StudyPanelScene` and `VerseSelectionScene` lay them out.
final class NativeRootPageController: PlatformViewController {
    let main: RootEntryRecord
    private let mainController: PlatformViewController
    private var detail: RootEntryRecord?
    private var panel: RootEntryRecord?
    /// A screen beside the main one, at its trailing side (a book beside the Books list), and how wide.
    private var trailingPane: RootEntryRecord?
    private var trailingPaneWidth: CGFloat = 0
    private let trailingPaneSeparator = SeparatorLineView()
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
    init(
        main: RootEntryRecord,
        content: PlatformViewController?,
        onReadingFractionCommit: @escaping (CGFloat) -> Void
    ) {
        self.main = main
        mainController = content ?? main.screen?.viewController ?? PlatformHostingController(rootView: EmptyView())
        self.onReadingFractionCommit = onReadingFractionCommit
        super.init(nibName: nil, bundle: nil)
    }

    @available(*, unavailable)
    required init?(coder: NSCoder) {
        fatalError("init(coder:) is not supported")
    }

    /// Whether this page shows the entry's screen, as its main entry, its study or its panel.
    func shows(_ record: RootEntryRecord) -> Bool {
        main === record || detail === record || panel === record || trailingPane === record
    }

    /// How much of the page's bottom its screens cover with a bar or the narrow verse selection panel, which the
    /// root's snackbar and background study card stay above.
    var bottomOverlayHeight: CGFloat {
        let panelHeight = isWide ? 0 : panel?.panelHeight ?? 0
        return max(main.bottomOverlayHeight, detail?.bottomOverlayHeight ?? 0, panelHeight)
    }

    /// The panel takes no back swipe (nor the Mac's Back command): it closes through its own controls, which clear the
    /// selection, so going back would pop the reader under it while the shared stack only drops the panel.
    var acceptsBackSwipe: Bool {
        panel == nil
    }

    #if os(iOS)
    override func viewDidLoad() {
        super.viewDidLoad()
        view.backgroundColor = .systemBackground
        addDivider()
    }

    override func viewDidLayoutSubviews() {
        super.viewDidLayoutSubviews()
        layoutPanes()
    }
    #else
    override func loadView() {
        view = FlippedView()
    }

    override func viewDidLoad() {
        super.viewDidLoad()
        addDivider()
    }

    override func viewDidLayout() {
        super.viewDidLayout()
        layoutPanes()
    }
    #endif

    func update(
        detail: RootEntryRecord?,
        panel: RootEntryRecord?,
        trailingPane: RootEntryRecord? = nil,
        trailingPaneWidth: CGFloat = 0,
        isWide: Bool,
        readingFraction: CGFloat,
        fractionRange: ClosedRange<CGFloat>
    ) {
        loadViewIfNeeded()
        self.detail = detail
        self.panel = panel
        self.trailingPane = trailingPane
        self.trailingPaneWidth = trailingPaneWidth
        self.isWide = isWide
        if !isDraggingDivider {
            self.readingFraction = readingFraction
        }
        self.fractionRange = fractionRange
        panel?.onPanelHeightChange = { [weak self] in self?.view.invalidateLayout() }
        // Screens that left this page (a study no longer beside its day) go, unless another page took them already.
        let kept = [
            mainController,
            detail?.screen?.viewController,
            panel?.screen?.viewController,
            trailingPane?.screen?.viewController,
        ].compactMap { $0 }
        for child in children where !kept.contains(where: { $0 === child }) {
            unembed(child)
        }
        if let detailScreen = detail?.screen {
            embedPane(detailScreen.viewController)
        }
        if let panelScreen = panel?.screen {
            embedPane(panelScreen.viewController)
        }
        if let paneScreen = trailingPane?.screen {
            embedPane(paneScreen.viewController)
        }
        view.invalidateLayout()
    }

    private func addDivider() {
        trailingPaneSeparator.isHidden = true
        divider.isHidden = true
        divider.addGestureRecognizer(PlatformPanGestureRecognizer(target: self, action: #selector(dragDivider)))
        view.addSubview(divider)
        view.addSubview(trailingPaneSeparator)
        embedPane(mainController)
    }

    private func layoutPanes() {
        let bounds = view.bounds
        trailingPaneSeparator.isHidden = trailingPane == nil
        if let paneController = trailingPane?.screen?.viewController {
            // The main screen keeps the room the pane leaves, with its own bars: the tab bar and the list's search
            // and filters stay in reach beside the pane.
            divider.isHidden = true
            let width = min(trailingPaneWidth, bounds.width)
            let paneX = bounds.width - width
            setFrame(of: mainController.view, CGRect(x: 0, y: 0, width: paneX, height: bounds.height))
            setFrame(of: paneController.view, CGRect(x: paneX, y: 0, width: width, height: bounds.height))
            setFrame(of: trailingPaneSeparator, CGRect(x: paneX - 0.5, y: 0, width: 0.5, height: bounds.height))
            return
        }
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
    private func setFrame(of view: PlatformView, _ frame: CGRect) {
        guard self.view.isRightToLeft else {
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

    @objc private func dragDivider(_ gesture: PlatformPanGestureRecognizer) {
        let width = view.bounds.width
        guard width > 0 else { return }
        let sign: CGFloat = view.isRightToLeft ? -1 : 1
        switch gesture.state {
        case .began:
            isDraggingDivider = true
            dragStartFraction = readingFraction
        case .changed:
            let fraction = dragStartFraction + sign * gesture.translation(in: view).x / width
            readingFraction = min(max(fraction, fractionRange.lowerBound), fractionRange.upperBound)
            view.invalidateLayout()
        case .ended, .cancelled, .failed:
            isDraggingDivider = false
            onReadingFractionCommit(readingFraction)
        default:
            break
        }
    }

    /// Adds a pane under the divider, taking it from the page that showed it before.
    private func embedPane(_ child: PlatformViewController) {
        guard child.parent !== self else { return }
        if child.parent != nil {
            unembed(child)
        }
        embed(child, below: divider)
    }
}

/// A hairline in the system's separator color, which follows the window's appearance.
private final class SeparatorLineView: PlatformView {
    override init(frame: CGRect) {
        super.init(frame: frame)
        #if os(iOS)
        backgroundColor = .separator
        isAccessibilityElement = false
        #else
        wantsLayer = true
        setAccessibilityElement(false)
        #endif
    }

    @available(*, unavailable)
    required init?(coder: NSCoder) {
        fatalError("init(coder:) is not supported")
    }

    #if os(macOS)
    override var wantsUpdateLayer: Bool {
        true
    }

    override func updateLayer() {
        layer?.backgroundColor = NSColor.separatorColor.cgColor
    }
    #endif
}

/// The handle between the two panes, which the user drags to share the width, as `StudyPanelScene`'s divider.
private final class PaneDividerView: PlatformView {
    static let width: CGFloat = 20

    private let line = PlatformView()
    private let grip = PlatformView()

    override init(frame: CGRect) {
        super.init(frame: frame)
        #if os(iOS)
        backgroundColor = .systemBackground
        line.backgroundColor = .separator
        grip.backgroundColor = .tertiaryLabel
        grip.layer.cornerRadius = 2
        isAccessibilityElement = false
        #else
        wantsLayer = true
        line.wantsLayer = true
        grip.wantsLayer = true
        grip.layer?.cornerRadius = 2
        setAccessibilityElement(false)
        #endif
        addSubview(line)
        addSubview(grip)
    }

    @available(*, unavailable)
    required init?(coder: NSCoder) {
        fatalError("init(coder:) is not supported")
    }

    #if os(iOS)
    override func layoutSubviews() {
        super.layoutSubviews()
        layoutHandle(scale: window?.screen.scale ?? 2)
    }
    #else
    override var isFlipped: Bool {
        true
    }

    override var wantsUpdateLayer: Bool {
        true
    }

    /// The layers' colors follow the window's appearance, so they are set again whenever it changes.
    override func updateLayer() {
        layer?.backgroundColor = NSColor.windowBackgroundColor.cgColor
        line.layer?.backgroundColor = NSColor.separatorColor.cgColor
        grip.layer?.backgroundColor = NSColor.tertiaryLabelColor.cgColor
    }

    override func layout() {
        super.layout()
        layoutHandle(scale: window?.backingScaleFactor ?? 2)
    }

    override func resetCursorRects() {
        addCursorRect(bounds, cursor: .resizeLeftRight)
    }
    #endif

    private func layoutHandle(scale: CGFloat) {
        line.frame = CGRect(x: (bounds.width - 1 / scale) / 2, y: 0, width: 1 / scale, height: bounds.height)
        grip.frame = CGRect(x: (bounds.width - 4) / 2, y: (bounds.height - 32) / 2, width: 4, height: 32)
    }
}
