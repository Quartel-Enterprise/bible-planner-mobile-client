import Shared

/// Maps the theme and app language sheets' state to text and SF Symbols in the in-app language.
struct PreferencesText: Equatable, LocalizedStringTable {
    static let table = "Preferences"

    let localization: NativeLocalization

    func themeTitle(_ theme: ThemeKind) -> String {
        switch theme {
        case .light: text("theme_light")
        case .dark: text("theme_dark")
        case .system: text("theme_system")
        }
    }

    func themeSymbol(_ theme: ThemeKind) -> String {
        switch theme {
        case .light: "sun.max"
        case .dark: "moon"
        case .system: "circle.lefthalf.filled"
        }
    }

    func contrastTitle(_ contrast: ContrastKind) -> String {
        switch contrast {
        case .standard: text("contrast_standard")
        case .medium: text("contrast_medium")
        case .high: text("contrast_high")
        }
    }

    /// The language's name in the in-app language, as the profile and the support email show it too.
    func languageName(_ language: Language) -> String {
        switch LanguageKind(language) {
        case .english: text("language_english")
        case .portugueseBrazil: text("language_portuguese_brazil")
        case .spanish: text("language_spanish")
        case nil: language.name
        }
    }
}
