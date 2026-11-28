import Shared

/*
 * Kotlin enums reach Swift as classes, so these Swift enums mirror them by `name` to get exhaustive switches.
 * A name Kotlin adds later is left out of the menus until it gets its own text and symbol here.
 */

enum BookFilterKind: String {
    case onlyRead = "OnlyRead"
    case onlyUnread = "OnlyUnread"
    case favorites = "Favorites"

    init?(_ type: BookFilterType) {
        self.init(rawValue: type.name)
    }
}

enum BookSortKind: String {
    case alphabeticalAscending = "AlphabeticalAscending"
    case alphabeticalDescending = "AlphabeticalDescending"

    init?(_ order: BookSortOrder) {
        self.init(rawValue: order.name)
    }
}

enum BookLayoutKind: String {
    case list = "List"
    case grid = "Grid"

    init(_ format: BookLayoutFormat) {
        self = BookLayoutKind(rawValue: format.name) ?? .list
    }
}

extension BookGroupPresentationModel {
    /// A stable identity for the group's section, which a book changing inside the group keeps.
    var groupKey: String {
        NativeBookNames.shared.getGroupKey(group: group)
    }
}
