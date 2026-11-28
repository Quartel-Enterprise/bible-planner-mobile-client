import Shared
import SwiftUI

/// Maps the profile's state to text in the in-app language.
struct ProfileText: Equatable, LocalizedStringTable {
    static let table = "Profile"
    private static let separator = " · "

    let localization: NativeLocalization

    func alertText(_ alert: ProfileAlert) -> String {
        switch alert {
        case .noProgressToDelete: text("no_progress_to_delete")
        case .message(.deleteAccountRequiresInternet): text("delete_account_requires_internet")
        case .message(.loginRequiresInternet): text("login_requires_internet")
        case .message(.logoutRequiresInternet): text("logout_requires_internet")
        case .message(.upToDate): text("up_to_date")
        case .message(.updateCheckFailed): text("update_check_failed")
        }
    }

    // MARK: Account

    func accountTitle(_ account: AccountStatusModel) -> String {
        switch account {
        case let loggedIn as AccountStatusModelLoggedIn: loggedIn.profile.displayName ?? text("no_name")
        case is AccountStatusModelError: text("account_error_title")
        default: text("logged_out_title")
        }
    }

    func accountSubtitle(_ account: AccountStatusModel) -> String {
        switch account {
        case let loggedIn as AccountStatusModelLoggedIn: loggedIn.profile.email
        case is AccountStatusModelError: text("account_error_subtitle")
        default: text("logged_out_subtitle")
        }
    }

    // MARK: Annotations

    func annotationsSummary(_ summary: AnnotationsSummaryModel) -> String {
        let highlights = Int(summary.highlightCount)
        let saved = Int(summary.savedCount)
        let notes = Int(summary.noteCount)
        guard highlights + saved + notes > 0 else { return text("annotations_summary_empty") }
        return [
            format("annotations_highlight_count", highlights),
            format("annotations_saved_count", saved),
            format("annotations_note_count", notes),
        ].joined(separator: Self.separator)
    }

    func otherVersionsSummary(_ summary: AnnotationsSummaryModel) -> String? {
        guard !summary.otherVersions.isEmpty else { return nil }
        return summary.otherVersions
            .map { format("annotations_other_version_count", Int($0.count), $0.versionAbbreviation) }
            .joined(separator: Self.separator)
    }

    // MARK: Preferences

    /// The theme, and the color scheme Compose draws it with, as the shared state reports them.
    func themeSubtitle(_ state: ProfileUiState) -> String? {
        guard let theme = NativeLoadable.shared.valueOrNull(loadable: state.theme) as? Theme else { return nil }
        let themeName = themeName(theme)
        guard let colorScheme = NativeLoadable.shared.valueOrNull(loadable: state.colorScheme) as? ProfileColorScheme,
              let colorSchemeName = colorSchemeName(colorScheme)
        else { return themeName }
        return "\(themeName) • \(colorSchemeName)"
    }

    func languageSubtitle(_ state: ProfileUiState) -> String? {
        guard let language = NativeLoadable.shared.valueOrNull(loadable: state.selectedLanguage) as? Language else {
            return nil
        }
        return PreferencesText(localization: localization).languageName(language)
    }

    /// The version's name, with how much of it has downloaded while a download runs. Rounded down, as the shared
    /// screen does, so an unfinished download never reads 100%.
    func bibleVersionSubtitle(_ state: ProfileUiState) -> String? {
        guard let name = NativeLoadable.shared.valueOrNull(loadable: state.bibleVersionName) as? String else {
            return nil
        }
        guard let progress = NativeLoadable.shared.valueOrNull(loadable: state.bibleDownloadProgress) as? NSNumber else {
            return name
        }
        let percent = Double(progress.floatValue)
            .formatted(.percent.precision(.fractionLength(0)).rounded(rule: .down).locale(locale))
        return "\(name) (\(percent))"
    }

    func planStartDateSubtitle(_ state: ProfileUiState) -> String? {
        guard let startDate = NativeLoadable.shared.valueOrNull(loadable: state.planStartDate) as? NSObject,
              let planDate = PlanDate(kotlinIsoDate: startDate.description)
        else { return nil }
        let dateText = planDate.mediumText(locale: locale)
        guard startDate.description == state.currentDate.description else { return dateText }
        return format("today_date", dateText)
    }

    func studySuggestionSubtitle(_ state: ProfileUiState) -> String? {
        guard let settings = NativeLoadable.shared.valueOrNull(loadable: state.studySuggestion)
            as? StudySuggestionSettingsModel
        else { return nil }
        guard settings.isEnabled else { return text("study_suggestion_disabled") }
        return settings.mode == StudySuggestionMode.banner
            ? text("study_suggestion_enabled_banner")
            : text("study_suggestion_enabled_dialog")
    }

    private func themeName(_ theme: Theme) -> String {
        switch ThemeKind(theme) {
        case .light: text("theme_light")
        case .dark: text("theme_dark")
        case .system, nil: text("theme_system")
        }
    }

    private func colorSchemeName(_ colorScheme: ProfileColorScheme) -> String? {
        switch ProfileColorSchemeKind(colorScheme) {
        case .dynamicColors: text("dynamic_colors")
        case .standardContrast: text("contrast_standard")
        case .mediumContrast: text("contrast_medium")
        case .highContrast: text("contrast_high")
        case nil: nil
        }
    }
}
