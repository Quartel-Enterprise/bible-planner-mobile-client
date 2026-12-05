import Shared
import SwiftUI
#if os(iOS)
import UIKit
#else
import AppKit
#endif

// The iOS and macOS apps compile the same SwiftUI screens: UIKit hosts them on iOS and AppKit on macOS. These names
// stand for whichever one the app is built for, so a screen only branches where the two platforms differ in behavior.

#if os(iOS)
typealias PlatformViewController = UIViewController
typealias PlatformHostingController<Content: View> = UIHostingController<Content>
typealias PlatformView = UIView
typealias PlatformPanGestureRecognizer = UIPanGestureRecognizer
typealias PlatformImage = UIImage
typealias PlatformFont = UIFont
#else
typealias PlatformViewController = NSViewController
typealias PlatformHostingController<Content: View> = NSHostingController<Content>
typealias PlatformView = NSView
typealias PlatformPanGestureRecognizer = NSPanGestureRecognizer
typealias PlatformImage = NSImage
typealias PlatformFont = NSFont

/// A view whose origin is its top left corner, as UIKit's, so the root lays its views out from the top down on both.
final class FlippedView: NSView {
    override var isFlipped: Bool {
        true
    }
}

extension NSFont {
    /// UIKit's line height, which AppKit doesn't name: the distance between two baselines without extra spacing.
    var lineHeight: CGFloat {
        ascender - descender + leading
    }
}

extension Color {
    /// The shared screens name their backgrounds and fills by UIKit's semantic colors; these are AppKit's closest.
    init(uiColor: NSColor) {
        self.init(nsColor: uiColor)
    }
}

extension NSColor {
    static var systemBackground: NSColor { .windowBackgroundColor }
    static var secondarySystemBackground: NSColor { .controlBackgroundColor }
    static var systemGroupedBackground: NSColor { .windowBackgroundColor }
    static var secondarySystemGroupedBackground: NSColor { .controlBackgroundColor }
    static var separator: NSColor { .separatorColor }
    static var tertiaryLabel: NSColor { .tertiaryLabelColor }
}
#endif

extension PlatformViewController {
    /// Adds `child` with its view, over the other subviews of `container` (this controller's view by default), or
    /// below `sibling`.
    func embed(_ child: PlatformViewController, in container: PlatformView? = nil, below sibling: PlatformView? = nil) {
        addChild(child)
        let container: PlatformView = container ?? view
        #if os(iOS)
        if let sibling {
            container.insertSubview(child.view, belowSubview: sibling)
        } else {
            container.addSubview(child.view)
        }
        child.didMove(toParent: self)
        #else
        if let sibling {
            container.addSubview(child.view, positioned: .below, relativeTo: sibling)
        } else {
            container.addSubview(child.view)
        }
        #endif
    }

    /// Removes a child `embed` added, with its view.
    func unembed(_ child: PlatformViewController) {
        #if os(iOS)
        child.willMove(toParent: nil)
        #endif
        child.view.removeFromSuperview()
        child.removeFromParent()
    }
}

extension PlatformView {
    /// Lays the view out again on the next pass.
    func invalidateLayout() {
        #if os(iOS)
        setNeedsLayout()
        #else
        needsLayout = true
        #endif
    }

    var isRightToLeft: Bool {
        #if os(iOS)
        effectiveUserInterfaceLayoutDirection == .rightToLeft
        #else
        userInterfaceLayoutDirection == .rightToLeft
        #endif
    }
}

extension Image {
    init(platformImage: PlatformImage) {
        #if os(iOS)
        self.init(uiImage: platformImage)
        #else
        self.init(nsImage: platformImage)
        #endif
    }
}

extension View {
    /// The navigation bar's small title. The Mac has no large titles: the window's toolbar shows the title.
    func inlineNavigationTitle() -> some View {
        #if os(iOS)
        navigationBarTitleDisplayMode(.inline)
        #else
        self
        #endif
    }

    func largeNavigationTitle() -> some View {
        #if os(iOS)
        navigationBarTitleDisplayMode(.large)
        #else
        self
        #endif
    }

    /// A list row that stands as a card. iOS's grouped list already draws every section as one. The Mac's inset list
    /// draws plain rows, so there the row gets the fill a Mac panel uses, for content that is a summary and not a
    /// row of a table.
    @ViewBuilder
    func cardListRow() -> some View {
        #if os(iOS)
        self
        #else
        padding(.horizontal, 8)
            .padding(.vertical, 6)
            .listRowBackground(RoundedRectangle(cornerRadius: 10).fill(.fill.quaternary))
            .listRowSeparator(.hidden)
        #endif
    }

    /// Closer list sections where the screen is short, as on an iPhone on its side.
    @ViewBuilder
    func compactListSections(_ isCompact: Bool) -> some View {
        #if os(iOS)
        listSectionSpacing(isCompact ? .compact : .default)
        #else
        self
        #endif
    }

    @ViewBuilder
    func navigationTitleSize(isLarge: Bool) -> some View {
        if isLarge {
            largeNavigationTitle()
        } else {
            inlineNavigationTitle()
        }
    }

    /// iOS's inset grouped list; the Mac draws its inset list, which groups its sections the same way.
    func groupedList() -> some View {
        #if os(iOS)
        listStyle(.insetGrouped)
        #else
        listStyle(.inset)
        #endif
    }
}

extension View {
    /// Centers a list's content in a column of at most `maxWidth` on a wide screen. As safe area padding, which adds
    /// to the list's own margins: a content margin replaces them, so a zero would take a grouped list's inset away.
    func readableColumn(maxWidth: CGFloat, isEnabled: Bool = true) -> some View {
        modifier(ReadableColumn(maxWidth: maxWidth, isEnabled: isEnabled))
    }
}

private struct ReadableColumn: ViewModifier {
    let maxWidth: CGFloat
    let isEnabled: Bool

    /// The padding, not the width, so a resize below the column's width doesn't redraw the list.
    @State private var padding: CGFloat = 0

    func body(content: Content) -> some View {
        content
            .safeAreaPadding(.horizontal, isEnabled ? padding : 0)
            .onGeometryChange(for: CGFloat.self) { geometry in
                max(((geometry.size.width - maxWidth) / 2).rounded(), 0)
            } action: { padding in
                self.padding = padding
            }
    }
}

extension ToolbarItemPlacement {
    /// The navigation bar's leading side on iOS, and the toolbar's leading side on the Mac.
    static var leadingBar: ToolbarItemPlacement {
        #if os(iOS)
        .topBarLeading
        #else
        .navigation
        #endif
    }

    /// The navigation bar's trailing side on iOS, and the toolbar's trailing side on the Mac.
    static var trailingBar: ToolbarItemPlacement {
        #if os(iOS)
        .topBarTrailing
        #else
        .primaryAction
        #endif
    }
}

extension SearchFieldPlacement {
    /// Always shown under the navigation bar on iOS, and in the window's toolbar on the Mac.
    static var alwaysShown: SearchFieldPlacement {
        #if os(iOS)
        .navigationBarDrawer(displayMode: .always)
        #else
        .toolbar
        #endif
    }
}

/// What the screens hand to the system: links, the clipboard and the share sheet.
enum PlatformActions {
    static func open(_ url: URL) {
        #if os(iOS)
        UIApplication.shared.open(url)
        #else
        NSWorkspace.shared.open(url)
        #endif
    }

    static func copy(_ text: String) {
        #if os(iOS)
        UIPasteboard.general.string = text
        #else
        NSPasteboard.general.clearContents()
        NSPasteboard.general.setString(text, forType: .string)
        #endif
    }

    /// The shared share sheet the Compose screens open, over the topmost screen.
    static func share(message: String, imageBytes: KotlinByteArray?) {
        #if os(iOS)
        ShareUtils_iosKt.shareContent(message: message, imageBytes: imageBytes)
        #else
        ShareUtils_macosKt.shareContent(message: message, imageBytes: imageBytes)
        #endif
    }

    /// Shares an image the screen already decoded, without reading and decoding it again.
    static func share(message: String, image: PlatformImage) {
        #if os(iOS)
        ShareUtils_iosKt.shareContent(message: message, image: image)
        #else
        ShareUtils_macosKt.shareContent(message: message, image: image)
        #endif
    }
}

extension View {
    /// A picker's segments. On iOS they fall back to a menu when they don't fit on one line. On the Mac they are
    /// always segments, with the label hidden from view (VoiceOver still reads it) so they fit a narrow pane:
    /// `ViewThatFits` measuring an AppKit segmented control inside a List row re-enters SwiftUI's accessibility graph
    /// while it updates, and the main thread loops in an AttributeGraph cycle for good whenever an accessibility client
    /// (VoiceOver, an automation tool) is running, leaving the screen on its spinner.
    @ViewBuilder
    func adaptiveSegmentedPickerStyle() -> some View {
        #if os(macOS)
        pickerStyle(.segmented)
            .labelsHidden()
        #else
        ViewThatFits(in: .horizontal) {
            pickerStyle(.segmented)
            pickerStyle(.menu)
        }
        #endif
    }
}

#if os(macOS)
extension View {
    /// Keeps `isRegular` on whether the view is wider than the 700 points the root splits its panes at, which a Mac
    /// window, with no size class, stands in for iOS's regular width with.
    func readsRegularWidth(_ isRegular: Binding<Bool>) -> some View {
        onGeometryChange(for: Bool.self) { $0.size.width > 700 } action: { isRegular.wrappedValue = $0 }
    }
}
#endif

/// A layout a screen switches to from a width of its own (a column beside its content, two columns). The screen keeps
/// whether it is that wide, not the width, so a resize that doesn't cross the threshold doesn't redraw it.
enum WideLayout {
    /// A first guess before the screen is measured, so its first frame already has the layout the first measure
    /// confirms: the device's screen on iOS, where a page spans it, and the app's window less its sidebar on the Mac.
    static func isLikely(atLeast minWidth: CGFloat) -> Bool {
        #if os(iOS)
        UIScreen.main.bounds.width >= minWidth
        #else
        (NSApplication.shared.mainWindow?.frame.width ?? 0) - macSidebarWidth >= minWidth
        #endif
    }

    #if os(macOS)
    /// About the width of the window's tab sidebar, which a screen doesn't get.
    private static let macSidebarWidth: CGFloat = 220
    #endif
}

extension View {
    /// Keeps `isWide` on whether the view is at least `minWidth` points wide.
    func readsWidth(atLeast minWidth: CGFloat, _ isWide: Binding<Bool>) -> some View {
        onGeometryChange(for: Bool.self) { $0.size.width >= minWidth } action: { isWide.wrappedValue = $0 }
    }
}

extension ImageRenderer {
    /// The rendered image as PNG. AppKit encodes the rendered bitmap directly, without a TIFF of it first.
    @MainActor
    var pngData: Data? {
        #if os(iOS)
        uiImage?.pngData()
        #else
        cgImage.flatMap { NSBitmapImageRep(cgImage: $0).representation(using: .png, properties: [:]) }
        #endif
    }
}

/// A SwiftUI screen the root shows as a page, with the screen's title and toolbar items in a bar. On iOS that is a
/// UIKit navigation controller: a SwiftUI NavigationStack inside the Compose interop view gets a zero leading layout
/// margin, which pins the title to the screen edge, and a UIKit navigation controller does not. On the Mac the window
/// draws the bar: the hosting controller hands it the screen's title and toolbar items. The exception is a tab under
/// the SwiftUI root, which `SwiftUITabScreen` hosts in a NavigationStack instead.
func makePageController(rootView: some View, prefersLargeTitles: Bool = false) -> PlatformViewController {
    #if os(iOS)
    let navigationController = UINavigationController(rootViewController: UIHostingController(rootView: rootView))
    navigationController.navigationBar.prefersLargeTitles = prefersLargeTitles
    return navigationController
    #else
    let controller = NSHostingController(rootView: AnyView(NavigationStack { rootView }))
    controller.sceneBridgingOptions = [.title, .toolbars]
    return controller
    #endif
}
