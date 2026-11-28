import Combine
import SwiftUI

extension View {
    /// Keeps `localization` on the in-app language, which the app language screen changes while the app runs by
    /// writing a new `AppleLanguages`.
    func followingAppLanguage(_ localization: Binding<NativeLocalization>) -> some View {
        onReceive(
            NotificationCenter.default
                .publisher(for: UserDefaults.didChangeNotification)
                .receive(on: DispatchQueue.main)
        ) { _ in
            // Any defaults write posts this; only a new AppleLanguages, set by the app language screen, matters.
            guard NativeLocalization.currentLanguageTag() != localization.wrappedValue.languageTag else { return }
            localization.wrappedValue = NativeLocalization.current()
        }
    }
}
