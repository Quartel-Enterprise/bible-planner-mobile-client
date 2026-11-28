import Shared

/*
 * Kotlin enums reach Swift as classes, so these Swift enums mirror them by `name` to get exhaustive switches.
 */

enum AnnotationTypeKind: String {
    case all = "ALL"
    case highlights = "HIGHLIGHTS"
    case saved = "SAVED"
    case notes = "NOTES"

    init(_ type: AnnotationTypeFilter) {
        self = AnnotationTypeKind(rawValue: type.name) ?? .all
    }
}

enum AnnotationPeriodKind: String {
    case any = "ANY"
    case today = "TODAY"
    case last7Days = "LAST_7_DAYS"
    case last30Days = "LAST_30_DAYS"
    case custom = "CUSTOM"

    init(_ period: AnnotationPeriod) {
        self = AnnotationPeriodKind(rawValue: period.name) ?? .any
    }
}
