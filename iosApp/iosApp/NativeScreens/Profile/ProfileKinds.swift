import Shared

/*
 * Kotlin enums reach Swift as classes, so these Swift enums mirror them by `name` to get exhaustive switches.
 */

enum ProfileMessageKind: String {
    case deleteAccountRequiresInternet = "DELETE_ACCOUNT_REQUIRES_INTERNET"
    case loginRequiresInternet = "LOGIN_REQUIRES_INTERNET"
    case logoutRequiresInternet = "LOGOUT_REQUIRES_INTERNET"
    case upToDate = "UP_TO_DATE"
    case updateCheckFailed = "UPDATE_CHECK_FAILED"

    init?(_ message: ProfileMessage) {
        self.init(rawValue: message.name)
    }
}

enum ProfileColorSchemeKind: String {
    case dynamicColors = "DYNAMIC_COLORS"
    case standardContrast = "STANDARD_CONTRAST"
    case mediumContrast = "MEDIUM_CONTRAST"
    case highContrast = "HIGH_CONTRAST"

    init?(_ colorScheme: ProfileColorScheme) {
        self.init(rawValue: colorScheme.name)
    }
}

/// A message of the shared screen, which shows it as a snackbar, shown here as an alert.
enum ProfileAlert: Equatable {
    case message(ProfileMessageKind)
    case noProgressToDelete
}

extension PlanDate {
    /// The date as the profile shows the plan's start, such as "Mar 3, 2025".
    func mediumText(locale: Locale) -> String {
        date.formatted(.dateTime.day().month(.abbreviated).year().locale(locale))
    }
}
