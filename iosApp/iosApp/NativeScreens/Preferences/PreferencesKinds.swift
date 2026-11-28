import Shared

/*
 * Kotlin enums reach Swift as classes, so these Swift enums mirror them by `name` to get exhaustive switches.
 * A name Kotlin adds later is left out until it gets its own text and symbol here.
 */

enum ThemeKind: String {
    case light = "LIGHT"
    case dark = "DARK"
    case system = "SYSTEM"

    init?(_ theme: Theme) {
        self.init(rawValue: theme.name)
    }
}

enum ContrastKind: String {
    case standard = "Standard"
    case medium = "Medium"
    case high = "High"

    init?(_ contrast: ContrastType) {
        self.init(rawValue: contrast.name)
    }
}

enum LanguageKind: String {
    case english = "ENGLISH"
    case portugueseBrazil = "PORTUGUESE_BRAZIL"
    case spanish = "SPANISH"

    init?(_ language: Language) {
        self.init(rawValue: language.name)
    }
}
