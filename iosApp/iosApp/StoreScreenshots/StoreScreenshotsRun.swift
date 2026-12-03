#if os(iOS) && DEBUG
import Foundation

/// The App Store captures' launch (docs/store-listing-screenshots.md): the iosAppStoreScreenshots UI test starts a
/// Debug build with `-StoreScreenshotsLanguage <tag> -StoreScreenshotsTheme dark|light -StoreScreenshotsScreen <code>`,
/// plus `-AppleLanguages` and `-AppleLocale`. The shared code then starts on a database of its own, seeds the sample
/// reading in that language and theme, and opens the screen. Compiled out of a release build, whose framework has no
/// seed either.
struct StoreScreenshotsRun {
    let languageTag: String
    let isDark: Bool
    let screenCode: String?

    /// Set only when the app was launched with `-StoreScreenshotsLanguage`, which a person never does.
    static let current: StoreScreenshotsRun? = {
        let defaults = UserDefaults.standard
        guard let languageTag = defaults.string(forKey: "StoreScreenshotsLanguage") else { return nil }
        let theme = defaults.string(forKey: "StoreScreenshotsTheme")
        precondition(theme == "dark" || theme == "light", "-StoreScreenshotsTheme is dark or light, not \(theme ?? "missing")")
        return StoreScreenshotsRun(
            languageTag: languageTag,
            isDark: theme == "dark",
            screenCode: defaults.string(forKey: "StoreScreenshotsScreen")
        )
    }()
}
#endif
