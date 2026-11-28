import Shared

/// Maps the contact support state to text in the in-app language.
struct ContactSupportText: Equatable, LocalizedStringTable {
    static let table = "ContactSupport"

    let localization: NativeLocalization

    func platformName(_ platform: Platform) -> String {
        switch platform {
        case is PlatformAndroid: text("platform_android")
        case is PlatformIos: text("platform_ios")
        case is PlatformWeb: text("platform_web")
        default: text("platform_desktop")
        }
    }

    /// Empty while the language loads, as the shared screen shows it.
    func languageName(_ state: ContactSupportUiState) -> String {
        guard let language = NativeLoadable.shared.valueOrNull(loadable: state.selectedLanguage) as? Language else {
            return ""
        }
        return PreferencesText(localization: localization).languageName(language)
    }

    func accountText(_ account: SupportAccountStatusModel) -> String {
        guard let loggedIn = account as? SupportAccountStatusModelLoggedIn else { return text("account_not_connected") }
        return loggedIn.user.email
    }

    /// Empty while the subscription loads, or where there is none to read.
    func subscriptionText(_ state: ContactSupportUiState) -> String {
        switch NativeLoadable.shared.valueOrNull(loadable: state.subscriptionStatus) {
        case is SubscriptionStatusPro: text("subscription_pro")
        case is SubscriptionStatusFree: text("subscription_free")
        default: ""
        }
    }
}
