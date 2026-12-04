import Observation
import SwiftUI

/// How much room the root's own overlays (its snackbar and the background study card) take above the tab bar, in
/// points. The root draws them over the tabs, where a tab's floating control also sits, so the root reports the room
/// here and the control moves above it instead of ending up covered and out of reach.
@Observable
final class RootBottomOverlay {
    static let shared = RootBottomOverlay()

    private(set) var height: CGFloat = 0

    func report(height: CGFloat) {
        if self.height != height {
            self.height = height
        }
    }
}
