import Shared
import StoreKit
#if os(iOS)
import UIKit
#else
import AppKit
#endif

final class StoreKitReviewRequester: AppleReviewRequester {
    func requestReview() -> Bool {
        MainActor.assumeIsolated {
            #if os(iOS)
            guard let scene = UIApplication.shared.connectedScenes
                .first(where: { $0.activationState == .foregroundActive }) as? UIWindowScene
            else {
                return false
            }
            AppStore.requestReview(in: scene)
            #else
            // StoreKit anchors the Mac prompt to a view controller: the front window's, whichever window has focus.
            let window = NSApplication.shared.keyWindow ?? NSApplication.shared.mainWindow
            guard let controller = window?.contentViewController else { return false }
            AppStore.requestReview(in: controller)
            #endif
            return true
        }
    }
}
