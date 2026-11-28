import Foundation

/// A screen's string table read in the in-app language, so each screen's text type only names its table.
protocol LocalizedStringTable {
    static var table: String { get }
    var localization: NativeLocalization { get }
}

extension LocalizedStringTable {
    var locale: Locale { localization.locale }

    func text(_ key: String) -> String {
        localization.text(key, table: Self.table)
    }

    /// Formats a string or a `.stringsdict` plural; integers go in as `Int` for the `%ld` specifiers.
    func format(_ key: String, _ arguments: CVarArg...) -> String {
        String(format: text(key), locale: locale, arguments: arguments)
    }
}
