import Shared
import SwiftUI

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
